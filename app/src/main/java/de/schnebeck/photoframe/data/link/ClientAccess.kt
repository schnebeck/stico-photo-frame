// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.data.webdav.PropfindParser
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.link.CatalogAccess
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.Invitation
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import java.io.IOException
import okhttp3.OkHttpClient

/** No account is stored, so there is no cloud to meet in. */
class NoAccountException : IOException("No account")

/** Lets clients in and keeps them out. Every client has its own folder and its own link to it. */
class ClientAccess(
    private val http: OkHttpClient,
    private val parser: PropfindParser,
    private val shares: ShareApi,
    private val store: ClientStore,
    private val account: suspend () -> FrameCredentials?,
) {
    /** Creates folder and link of a new client. The invitation is not stored and cannot be shown again. */
    suspend fun invite(name: String, role: ClientRole, invitedBy: String? = null): Invitation {
        val credentials = account() ?: throw NoAccountException()
        val frameId = frameId()
        val config = store.current()
        val folder = folderOf(credentials, frameId)
        createFrameFolder(credentials, frameId)
        createMeetingFolders(credentials, frameId)
        val id = LinkLayout.newId()
        val path = LinkLayout.clientFolder(id)
        createClientFolder(folder, path, FrameState(config.frameName, name, role))
        val password = LinkLayout.newPassword()
        val cloudPath = "/${LinkLayout.ROOT}/$frameId"
        val shareIds = mutableListOf<String>()
        try {
            val share = shares.create(credentials, "$cloudPath/$path", password, name, isWritable = true)
            shareIds += share.id
            if (role == ClientRole.MANAGER) {
                val readPassword = LinkLayout.newPassword()
                val catalogPath = "$cloudPath/${LinkLayout.CATALOG}"
                val catalog = shares.create(credentials, catalogPath, readPassword, name, isWritable = false)
                shareIds += catalog.id
                val access = CatalogAccess(catalog.token, readPassword)
                folder.writeText("$path/${LinkLayout.ACCESS_FILE}", LinkJson.encode(CatalogAccess.serializer(), access))
            }
            val record = ClientRecord(id, name, role, share.id, shareIds.getOrNull(1), invitedBy = invitedBy)
            store.update { it.with(record) }
            return Invitation(credentials.serverUrl, share.token, password, config.frameName)
        } catch (e: IOException) {
            // Half an access would be a door that nobody sees in the list
            shareIds.forEach { shares.delete(credentials, it) }
            folder.discard(path)
            throw e
        }
    }

    private suspend fun createClientFolder(folder: DavFolder, path: String, state: FrameState) {
        folder.createFolder(path)
        folder.createFolder("$path/${LinkLayout.PHOTOS}")
        folder.createFolder("$path/${LinkLayout.COMMANDS}")
        folder.createFolder("$path/${LinkLayout.REPLIES}")
        folder.writeText("$path/${LinkLayout.STATE_FILE}", LinkJson.encode(FrameState.serializer(), state))
    }

    /**
     * From now on the frame ignores the client. The link is deleted at once, or by [finishExclusions]
     * if the server cannot be reached.
     */
    suspend fun exclude(ids: Set<String>, dropsPhotos: Boolean) {
        store.update { config ->
            config.copy(
                clients = config.clients.map {
                    if (it.id in ids) it.copy(status = ClientStatus.EXCLUDING, dropsPhotos = dropsPhotos) else it
                },
            )
        }
        finishExclusions()
    }

    suspend fun finishExclusions() {
        val waiting = store.current().clients.filter { it.status == ClientStatus.EXCLUDING }
        if (waiting.isEmpty()) {
            return
        }
        val credentials = account() ?: throw NoAccountException()
        for (client in waiting) {
            client.shareIds.forEach { shares.delete(credentials, it) }
            cleanUp(credentials, client)
        }
    }

    private suspend fun cleanUp(credentials: FrameCredentials, client: ClientRecord) {
        val frameId = store.current().frameId ?: return
        val folder = folderOf(credentials, frameId)
        val path = LinkLayout.clientFolder(client.id)
        if (client.dropsPhotos) {
            folder.delete(path)
            store.update { it.without(client.id) }
        } else {
            folder.discard("$path/${LinkLayout.COMMANDS}")
            folder.discard("$path/${LinkLayout.REPLIES}")
            folder.discard("$path/${LinkLayout.STATE_FILE}")
            folder.discard("$path/${LinkLayout.ACCESS_FILE}")
            store.update { it.with(client.copy(status = ClientStatus.EXCLUDED)) }
        }
    }

    /**
     * To be called before the frame leaves its account. Photos and folders stay in the cloud; a link
     * that cannot be deleted now has to be deleted there by hand.
     */
    suspend fun forgetAll() {
        val credentials = account()
        for (client in store.current().clients.filter { it.status != ClientStatus.EXCLUDED }) {
            try {
                credentials?.let { account -> client.shareIds.forEach { shares.delete(account, it) } }
            } catch (e: IOException) {
                Log.w(TAG, "A link is left on the server: ${e.javaClass.simpleName}")
            }
        }
        store.update { LinkConfig(frameName = it.frameName) }
    }

    /** Folder of this frame in the cloud. */
    fun folderOf(credentials: FrameCredentials, frameId: String): DavFolder {
        val root = DavFolder.ofAccount(credentials.serverUrl, credentials.user).newBuilder()
            .addPathSegment(LinkLayout.ROOT).addPathSegment(frameId).build()
        return DavFolder(http, parser, root, credentials.user, credentials.appPassword)
    }

    /** Folder of this frame in the cloud, created if it is missing. Also a frame without clients has one. */
    suspend fun frameFolder(): DavFolder {
        val credentials = account() ?: throw NoAccountException()
        val frameId = frameId()
        createFrameFolder(credentials, frameId)
        return folderOf(credentials, frameId)
    }

    /** Chosen once for each account. */
    private suspend fun frameId(): String {
        val newId = LinkLayout.newId()
        return store.update { it.copy(frameId = it.frameId ?: newId) }.frameId ?: newId
    }

    /** All files of the account. */
    suspend fun accountFolder(): DavFolder = filesOf(account() ?: throw NoAccountException())

    /** Trash bin of the account. */
    suspend fun trashFolder(): DavFolder {
        val credentials = account() ?: throw NoAccountException()
        val root = DavFolder.ofTrash(credentials.serverUrl, credentials.user)
        return DavFolder(http, parser, root, credentials.user, credentials.appPassword)
    }

    private fun filesOf(credentials: FrameCredentials): DavFolder {
        val root = DavFolder.ofAccount(credentials.serverUrl, credentials.user)
        return DavFolder(http, parser, root, credentials.user, credentials.appPassword)
    }

    private suspend fun createFrameFolder(credentials: FrameCredentials, frameId: String) {
        val home = filesOf(credentials)
        home.createFolder(LinkLayout.ROOT)
        home.createFolder("${LinkLayout.ROOT}/$frameId")
    }

    private suspend fun createMeetingFolders(credentials: FrameCredentials, frameId: String) {
        val home = filesOf(credentials)
        val path = "${LinkLayout.ROOT}/$frameId"
        home.createFolder("$path/${LinkLayout.CLIENTS}")
        home.createFolder("$path/${LinkLayout.CATALOG}")
        home.createFolder("$path/${LinkLayout.CATALOG}/${LinkLayout.THUMBS}")
    }

    private companion object {
        const val TAG = "ClientAccess"
    }
}

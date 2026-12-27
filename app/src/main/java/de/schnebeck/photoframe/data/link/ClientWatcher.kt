// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.data.net.PayloadTooLargeException
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.LinkLayout

/** What a client has changed since the last look. */
data class ClientChange(val client: ClientRecord, val hasNewPhotos: Boolean, val hasNewCommands: Boolean)

/**
 * Finds changes by the versions of the folders. As long as nothing has happened, a look costs one
 * small request, whatever the number of clients.
 */
class ClientWatcher {
    private val seen = HashMap<String, String>()

    suspend fun look(folder: DavFolder, clients: List<ClientRecord>): List<ClientChange> {
        val top = folder.etag(LinkLayout.CLIENTS)
        val known = clients.map { it.id }.toSet()
        if (seen[LinkLayout.CLIENTS] == top && seen.keys.containsAll(known)) {
            return emptyList()
        }
        val versions = folder.list(LinkLayout.CLIENTS).items.associate { it.name to it.etag }
        val changes = clients.mapNotNull { client -> versions[client.id]?.let { lookAt(folder, client, it) } }
        // Remembered at the end, so that an interrupted look is repeated
        seen[LinkLayout.CLIENTS] = top
        return changes
    }

    /** To be called if the change of a client could not be handled, so that it is reported again. */
    fun forget(client: ClientRecord) {
        seen.keys.removeAll { it == LinkLayout.CLIENTS || it.startsWith(client.id) }
    }

    /** A client that fills its folder with rubbish must not keep the frame from the others. */
    private suspend fun lookAt(folder: DavFolder, client: ClientRecord, version: String): ClientChange? = try {
        changeOf(folder, client, version)
    } catch (e: PayloadTooLargeException) {
        Log.w(TAG, "A client is left out", e)
        seen[client.id] = version
        null
    }

    private suspend fun changeOf(folder: DavFolder, client: ClientRecord, version: String): ClientChange? {
        if (seen[client.id] == version) {
            return null
        }
        val parts = folder.list(LinkLayout.clientFolder(client.id)).items.associate { it.name to it.etag }
        val change = ClientChange(
            client = client,
            hasNewPhotos = isNew("${client.id}/photos", parts[LinkLayout.PHOTOS]),
            hasNewCommands = isNew("${client.id}/commands", parts[LinkLayout.COMMANDS]),
        )
        seen[client.id] = version
        return change.takeIf { it.hasNewPhotos || it.hasNewCommands }
    }

    private fun isNew(key: String, version: String?): Boolean =
        version != null && seen.put(key, version) != version

    private companion object {
        const val TAG = "ClientWatcher"
    }
}

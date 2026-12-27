// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.LinkLayout
import kotlinx.serialization.Serializable

@Serializable
enum class ClientStatus {
    ACTIVE,

    /** Ignored by the frame; its link still has to be deleted on the server. */
    EXCLUDING,

    /** Without a link. Only its photos are left. */
    EXCLUDED,
}

/** A client as the frame knows it. The password of its link is not kept. */
@Serializable
data class ClientRecord(
    val id: String,
    val name: String,
    val role: ClientRole,
    val shareId: String,
    /** Link of a manager to the catalogue. */
    val catalogShareId: String? = null,
    val status: ClientStatus = ClientStatus.ACTIVE,
    /** Whether the photos go together with the client. */
    val dropsPhotos: Boolean = false,
    /** Manager that has invited this client; null for an invitation on the frame. */
    val invitedBy: String? = null,
) {
    val shareIds: List<String>
        get() = listOfNotNull(shareId, catalogShareId)

    companion object {
        const val MAX_NAME_LENGTH = 40
    }
}

/** Identity of the frame in the cloud and its clients. */
@Serializable
data class LinkConfig(
    val frameId: String? = null,
    val frameName: String = "",
    val clients: List<ClientRecord> = emptyList(),
    /** Photos of the clients that a manager has deleted, the latest first. */
    val deleted: List<CatalogPhoto> = emptyList(),
) {
    val active: List<ClientRecord>
        get() = clients.filter { it.status == ClientStatus.ACTIVE }

    /** Folders with the photos of the clients, by their path in the account, and the names of the clients. */
    val photoFolders: Map<String, String>
        get() = clients.filter { it.status == ClientStatus.ACTIVE || !it.dropsPhotos }
            .associate { photoFolder(it.id) to it.name }

    /** Deleted photos that still have a folder to come back to. */
    val restorable: List<CatalogPhoto>
        get() = photoFolders.keys.let { folders -> deleted.filter { it.folder in folders } }

    fun photoFolder(client: String): String =
        "/${LinkLayout.ROOT}/$frameId/${LinkLayout.clientFolder(client)}/${LinkLayout.PHOTOS}"

    fun client(id: String): ClientRecord? = clients.firstOrNull { it.id == id }

    fun with(client: ClientRecord): LinkConfig =
        copy(clients = clients.filter { it.id != client.id } + client)

    fun withDeleted(photo: CatalogPhoto): LinkConfig =
        copy(deleted = (listOf(photo) + deleted.filter { it.path != photo.path }).take(MAX_DELETED))

    fun without(id: String): LinkConfig = copy(clients = clients.filter { it.id != id })

    companion object {
        private const val MAX_DELETED = 200
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.link.DavItem
import java.io.IOException
import java.net.HttpURLConnection

/**
 * Deletes photos of the clients in the cloud and brings them back from its trash bin. Only photos a
 * manager has deleted this way are listed; what clients remove themselves is their own business.
 */
class PhotoBin(
    private val access: ClientAccess,
    private val clients: ClientStore,
    private val photos: PhotoRepository,
) {
    /** Photos of the account stay untouched, because the frame only reads them. */
    suspend fun delete(chosen: List<Photo>) {
        val senders = clients.current().photoFolders
        val files = access.accountFolder()
        for (photo in chosen.filter { it.folder in senders }) {
            files.delete(photo.id)
            clients.update { it.withDeleted(CatalogPublisher.entryOf(photo, senders)) }
            photos.forget(photo.id)
        }
        try {
            dropLost(trashItems())
        } catch (e: IOException) {
            // The photos are deleted; only what can come back stays unchecked
            Log.w(TAG, "The trash bin cannot be read: ${e.javaClass.simpleName}")
        }
    }

    /** Returns the places of the photos that are back. */
    suspend fun restore(ids: Set<String>): List<String> {
        val items = trashItems()
        val trash = access.trashFolder()
        val restored = mutableListOf<String>()
        for (photo in clients.current().restorable.filter { it.id in ids }) {
            // The same place can have been emptied several times; the names end with the time
            val item = items.filter { it.isFrom(photo.path) }.maxByOrNull { it.name } ?: continue
            trash.move("$TRASH/${item.name}", "$RESTORE/${item.name}")
            clients.update { config -> config.copy(deleted = config.deleted.filter { it.path != photo.path }) }
            restored += photo.path
        }
        dropLost(items)
        return restored
    }

    /** Forgets photos the trash bin does not hold any more, or never has because it is switched off. */
    private suspend fun dropLost(items: List<DavItem>) {
        clients.update { config ->
            config.copy(deleted = config.deleted.filter { photo -> items.any { it.isFrom(photo.path) } })
        }
    }

    private suspend fun trashItems(): List<DavItem> = try {
        access.trashFolder().listTrash(TRASH).items
    } catch (e: HttpStatusException) {
        if (e.code != HttpURLConnection.HTTP_NOT_FOUND) {
            throw e
        }
        Log.i(TAG, "The cloud has no trash bin")
        emptyList()
    }

    private fun DavItem.isFrom(path: String): Boolean = origin?.trimStart('/') == path.trimStart('/')

    private companion object {
        const val TAG = "PhotoBin"
        const val TRASH = "trash"
        const val RESTORE = "restore"
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.image.ImageScaler
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.link.Catalog
import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** Keeps a list and small pictures of all photos in the cloud, from which the managers can choose. */
class CatalogPublisher(private val files: PhotoFiles) {
    private val scaler = ImageScaler(THUMB_QUALITY) { THUMB_EDGE }
    private var writtenIndex: String? = null

    /** Names of the small pictures in the cloud, kept up to date even if the work is interrupted. */
    private var writtenThumbs: MutableSet<String>? = null

    /**
     * [photos] are all photos on the device, the hidden ones too. The list comes first, because it is
     * useful before the last small picture has arrived. [onPart] is called again and again while
     * many of them come or go.
     */
    suspend fun publish(folder: DavFolder, photos: List<Photo>, config: LinkConfig, onPart: () -> Unit = {}) {
        val listed = excerptOf(photos, config.photoFolders.keys)
        val catalog = catalogOf(listed, config).copy(isExcerpt = listed.size < photos.size)
        val index = LinkJson.encode(Catalog.serializer(), catalog)
        if (index != writtenIndex) {
            folder.writeText("${LinkLayout.CATALOG}/${LinkLayout.INDEX_FILE}", index)
            writtenIndex = index
        }
        val wanted = listed.associateBy { it.file.name }
        val present = writtenThumbs ?: folder.list(THUMBS_PATH).items.map { it.name }.toMutableSet()
        writtenThumbs = present
        inParts((wanted - present).entries, onPart) { (name, photo) ->
            upload(folder, name, photo)
            present += name
        }
        // The small picture of a deleted photo helps to find it in the trash bin
        val kept = wanted.keys + present.intersect(catalog.deleted.map { it.id }.toSet())
        inParts(present - kept, onPart) { name ->
            folder.discard("$THUMBS_PATH/$name")
            present -= name
        }
    }

    private inline fun <T> inParts(items: Collection<T>, onPart: () -> Unit, action: (T) -> Unit) {
        for (part in items.chunked(PART)) {
            part.forEach(action)
            onPart()
        }
    }

    private suspend fun upload(folder: DavFolder, name: String, photo: Photo) = files.withDownloadFile { small ->
        val isReady = runInterruptible(Dispatchers.Default) {
            val bitmap = scaler.load(photo.file, null)
            bitmap?.let { scaler.write(it, small) }
            bitmap?.recycle()
            bitmap != null
        }
        if (isReady) {
            folder.upload("$THUMBS_PATH/$name", small, "image/jpeg")
        }
    }

    companion object {
        private const val THUMB_EDGE = 360
        private const val THUMB_QUALITY = 78

        /** Small pictures that arrive within a few seconds. */
        private const val PART = 10
        private const val THUMBS_PATH = "${LinkLayout.CATALOG}/${LinkLayout.THUMBS}"

        /** Every photo has a small picture in the cloud, and they shall arrive within an hour. */
        const val MAX_PHOTOS = 5_000

        /**
         * Marked photos and those from [senders] are all listed. Small folders follow completely, large ones with
         * their latest photos as far as there is room. [photos] begin with the oldest one.
         */
        fun excerptOf(photos: List<Photo>, senders: Set<String>, limit: Int = MAX_PHOTOS): List<Photo> {
            if (photos.size <= limit) {
                return photos
            }
            val (always, others) = photos.partition { it.isFavorite || it.isHidden || it.folder in senders }
            val chosen = always.map { it.id }.toMutableSet()
            others.groupBy { it.folder }.values.sortedBy { it.size }.forEach { folder ->
                chosen += folder.takeLast((limit - chosen.size).coerceAtLeast(0)).map { it.id }
            }
            return photos.filter { it.id in chosen }
        }

        fun catalogOf(photos: List<Photo>, config: LinkConfig): Catalog {
            val senders = config.photoFolders
            val present = photos.map { it.id }.toSet()
            val (hidden, visible) = photos.partition { it.isHidden }
            return Catalog(
                photos = visible.map { entryOf(it, senders) },
                hidden = hidden.map { entryOf(it, senders) },
                deleted = config.restorable.filter { it.path !in present },
            )
        }

        /** [senders] are the names of the clients by the folders of their photos. */
        fun entryOf(photo: Photo, senders: Map<String, String>) = CatalogPhoto(
            id = photo.file.name,
            path = photo.id,
            folder = photo.folder,
            caption = photo.caption,
            takenAt = photo.takenAt?.toString(),
            isFavorite = photo.isFavorite,
            sender = senders[photo.folder],
            isVideo = photo.video != null,
        )
    }
}

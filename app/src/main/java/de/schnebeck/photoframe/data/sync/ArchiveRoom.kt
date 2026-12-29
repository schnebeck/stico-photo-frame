// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.db.PhotoDao
import de.schnebeck.photoframe.data.db.PhotoEntity
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.webdav.RemotePicture

/**
 * Room on the device for a folder with subfolders, which can hold the photos of half a life. The free storage
 * and the memory of the app decide how many of them fit; the latest ones have priority.
 */
class ArchiveRoom(
    private val files: PhotoFiles,
    private val photoDao: PhotoDao,
    /** Photos of all folders together. The slideshow keeps a list of them in the memory. */
    val maxPhotos: Int = photosFor(Runtime.getRuntime().maxMemory()),
) {
    /** Whether older photos fit that had to stay in the cloud. The margin avoids a search for a few of them. */
    suspend fun hasRoomAgain(): Boolean =
        files.lackingForArchive(MARGIN_BYTES) <= 0 && photoDao.count() + MARGIN_PHOTOS <= maxPhotos

    /** [stored] are the photos of the folder on the device, [kept] the places of those that must not make way. */
    suspend fun shelfFor(stored: List<PhotoEntity>, kept: Set<String>) = Shelf(stored, kept, photoDao.count())

    /** The photos of one folder during a sync that brings the latest ones first. */
    inner class Shelf(stored: List<PhotoEntity>, kept: Set<String>, private var total: Int) {
        private val oldestFirst = ArrayDeque(stored.filter { it.remotePath !in kept }.sortedBy { it.time() })
        private var inFolder = stored.size

        /** Nothing older than this comes in, because it would push out something later. */
        private var threshold = Long.MIN_VALUE

        /** Whether something from the cloud is missing on the device, because it did not fit or had to go. */
        var isShortened = false
            private set

        /** Lets the oldest photos go until [picture] fits. Returns false if only later ones could make way. */
        suspend fun makeRoomFor(picture: RemotePicture): Boolean {
            val time = picture.lastModified?.toEpochMilli() ?: 0L
            if (time < threshold || !canFit(picture, time)) {
                isShortened = true
                return false
            }
            while (!fits(picture)) {
                isShortened = true
                val oldest = oldestFirst.removeFirstOrNull() ?: return false
                photoDao.delete(listOf(oldest.remotePath))
                files.delete(oldest)
                threshold = oldest.time()
                inFolder--
                total--
            }
            return true
        }

        fun onArrived() {
            inFolder++
            total++
        }

        /** Small devices get a basic stock of photos as long as there is any storage left. */
        private fun fits(picture: RemotePicture): Boolean {
            val hasStorage = files.lackingForArchive(picture.neededBytes()) <= 0
            return total < maxPhotos && (hasStorage || !picture.isVideo && inFolder < BASIC_STOCK)
        }

        private fun canFit(picture: RemotePicture, time: Long): Boolean {
            if (fits(picture)) {
                return true
            }
            val older = oldestFirst.takeWhile { it.time() < time }
            // One photo takes the place of another; a video may need the place of hundreds
            val isEnough = !picture.isVideo ||
                older.sumOf { files.sizeOf(it) } >= files.lackingForArchive(picture.neededBytes())
            return older.isNotEmpty() && isEnough
        }
    }

    companion object {
        private const val BASIC_STOCK = 1_000
        private const val MARGIN_PHOTOS = 200
        private const val MARGIN_BYTES = 256L * 1024L * 1024L

        /** Memory of the app for each photo; the list itself takes about a third of it. */
        private const val BYTES_PER_PHOTO = 10L * 1024L
        private const val MIN_PHOTOS = 5_000L
        private const val MAX_PHOTOS = 50_000L

        fun photosFor(memory: Long): Int = (memory / BYTES_PER_PHOTO).coerceIn(MIN_PHOTOS, MAX_PHOTOS).toInt()

        private fun PhotoEntity.time(): Long = lastModifiedMillis ?: 0L

        /** Photos are scaled down, so their size in the cloud says nothing. */
        private fun RemotePicture.neededBytes(): Long = if (isVideo) size ?: 0L else 0L
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.db.FolderDao
import de.schnebeck.photoframe.data.db.FolderEntity
import de.schnebeck.photoframe.data.db.PhotoDao
import de.schnebeck.photoframe.data.db.PhotoEntity
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.image.StorageFullException
import de.schnebeck.photoframe.data.net.toConnectionError
import de.schnebeck.photoframe.data.webdav.RemotePicture
import de.schnebeck.photoframe.data.webdav.WebDavClient
import de.schnebeck.photoframe.domain.model.FrameCredentials
import java.io.IOException

/** Makes the local cache equal to the remote folders and transfers only what has changed. */
class PhotoSyncer(
    private val webDav: WebDavClient,
    private val importer: PhotoImporter,
    private val photoDao: PhotoDao,
    private val folderDao: FolderDao,
    private val files: PhotoFiles,
    private val room: ArchiveRoom,
) {
    suspend fun sync(
        credentials: FrameCredentials,
        plan: SyncPlan,
        onProgress: (SyncProgress) -> Unit = {},
    ): SyncReport {
        val tree = FolderTree(plan.folders, plan.deep)
        assignPhotos(tree)
        folderDao.deleteOutside(plan.folders)
        val report = SyncReport.Builder()
        for (folder in plan.folders) {
            try {
                syncFolder(credentials, folder, plan, tree, report, onProgress)
            } catch (_: StorageFullException) {
                report.isStorageFull = true
                break
            } catch (e: IOException) {
                report.folderErrors[folder] = e.toConnectionError()
            }
        }
        files.retainOnly(photoDao.fileNames().toSet())
        return report.build()
    }

    /** Stored photos follow another choice of folders; those that no folder wants any more are dropped. */
    private suspend fun assignPhotos(tree: FolderTree) {
        val changed = photoDao.places()
            .groupBy { tree.ownerOf(it.remotePath) to it.folder }
            .filterKeys { (owner, folder) -> owner != folder }
        for ((change, places) in changed) {
            val owner = change.first
            for (paths in places.map { it.remotePath }.chunked(MAX_PATHS)) {
                if (owner == null) photoDao.delete(paths) else photoDao.move(paths, owner)
            }
        }
    }

    private suspend fun syncFolder(
        credentials: FrameCredentials,
        folder: String,
        plan: SyncPlan,
        tree: FolderTree,
        report: SyncReport.Builder,
        onProgress: (SyncProgress) -> Unit,
    ) {
        // Whoever wants videos needs another selection from the same folder
        val videoMark = if (plan.withVideos) VIDEO_MARK else ""
        val state = webDav.folderEtag(credentials, folder) + videoMark + tree.reachOf(folder)
        val known = folderDao.etag(folder)
        if (known == state) {
            return
        }
        if (known == state + CUT_MARK || known == state + FULL_MARK && !room.hasRoomAgain()) {
            report.shortened += folder
            return
        }
        val isDeep = folder in plan.deep
        val found = if (isDeep) {
            webDav.picturesBelow(credentials, folder, room.maxPhotos) { tree.ownerOf(it) == folder }
        } else {
            webDav.pictures(credentials, folder)
        }
        val allImages = VideoChoice.of(found, plan.withVideos)
        val remoteImages = if (folder in plan.limited && allImages.size > MAX_LIMITED_PHOTOS) {
            allImages.latest(MAX_LIMITED_PHOTOS)
        } else {
            allImages
        }
        val stored = photoDao.inFolder(folder)
        val isCut = isDeep && found.size >= room.maxPhotos
        val gone = goneFrom(stored, remoteImages, if (isCut) plan.kept else emptySet())
        gone.chunked(MAX_PATHS).forEach { photoDao.delete(it) }
        report.removed += gone.size
        val localEtags = stored.associate { it.remotePath to it.etag }
        val changed = remoteImages.filter { localEtags[it.path] != it.etag }
        val outdated = gone + changed.map { it.path }
        val shelf = if (isDeep) room.shelfFor(stored.filter { it.remotePath !in outdated }, plan.kept) else null
        val isComplete = importAll(credentials, folder, changed, shelf, report, onProgress)
        val mark = when {
            shelf?.isShortened == true -> FULL_MARK
            isCut -> CUT_MARK
            else -> ""
        }
        if (mark.isNotEmpty()) {
            report.shortened += folder
        }
        // An incomplete folder keeps its old etag and is therefore listed again by the next sync
        if (isComplete) {
            folderDao.upsert(FolderEntity(folder, state + mark))
        }
    }

    /**
     * Places of the [stored] photos that are not in the cloud any more. A search that ends early says nothing
     * about older photos, so those in [kept] stay.
     */
    private fun goneFrom(stored: List<PhotoEntity>, remote: List<RemotePicture>, kept: Set<String>): Set<String> {
        val present = remote.map { it.path }.toSet()
        val end = remote.minOfOrNull { it.lastModified?.toEpochMilli() ?: 0L } ?: 0L
        return stored
            .filter { it.remotePath !in present }
            .filterNot { it.remotePath in kept && (it.lastModifiedMillis ?: 0L) <= end }
            .map { it.remotePath }
            .toSet()
    }

    /** Returns whether every image has arrived. A lost connection ends the run early. */
    private suspend fun importAll(
        credentials: FrameCredentials,
        folder: String,
        images: List<RemotePicture>,
        shelf: ArchiveRoom.Shelf?,
        report: SyncReport.Builder,
        onProgress: (SyncProgress) -> Unit,
    ): Boolean {
        var isComplete = true
        var failuresInARow = 0
        val inOrder = if (shelf == null) images else images.latest(images.size)
        for ((index, image) in inOrder.withIndex()) {
            onProgress(SyncProgress(folder, index, images.size))
            if (shelf == null && image.isVideo && !files.hasSpaceForVideo(image.size ?: 0L)) {
                continue
            }
            if (shelf != null && !shelf.makeRoomFor(image)) {
                if (image.isVideo) continue else break
            }
            try {
                photoDao.upsert(importer.import(credentials, folder, image))
                shelf?.onArrived()
                report.downloaded++
                failuresInARow = 0
            } catch (e: StorageFullException) {
                throw e
            } catch (e: IOException) {
                isComplete = false
                report.failed++
                failuresInARow++
                if (failuresInARow >= MAX_FAILURES_IN_A_ROW) {
                    throw e
                }
            }
        }
        return isComplete
    }

    private fun List<RemotePicture>.latest(count: Int): List<RemotePicture> =
        sortedByDescending { it.lastModified }.take(count)

    private companion object {
        const val MAX_LIMITED_PHOTOS = 500
        const val MAX_FAILURES_IN_A_ROW = 3
        const val VIDEO_MARK = "+videos"

        /** Older photos did not fit. They follow as soon as there is room again. */
        const val FULL_MARK = "+full"

        /** The search ended before the oldest photos, and another one would end at the same place. */
        const val CUT_MARK = "+cut"

        /** Older versions of SQLite take less than 1000 values in one statement. */
        const val MAX_PATHS = 500
    }
}

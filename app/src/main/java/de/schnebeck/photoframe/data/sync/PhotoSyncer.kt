// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.db.FolderDao
import de.schnebeck.photoframe.data.db.FolderEntity
import de.schnebeck.photoframe.data.db.PhotoDao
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
) {
    /** Of the folders in [limited], only the latest photos up to a fixed number are taken. */
    suspend fun sync(
        credentials: FrameCredentials,
        folders: List<String>,
        limited: Set<String> = emptySet(),
        withVideos: Boolean = true,
        onProgress: (SyncProgress) -> Unit = {},
    ): SyncReport {
        photoDao.deleteOutside(folders)
        folderDao.deleteOutside(folders)
        val report = SyncReport.Builder()
        for (folder in folders) {
            try {
                syncFolder(credentials, folder, folder in limited, withVideos, report, onProgress)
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

    private suspend fun syncFolder(
        credentials: FrameCredentials,
        folder: String,
        isLimited: Boolean,
        withVideos: Boolean,
        report: SyncReport.Builder,
        onProgress: (SyncProgress) -> Unit,
    ) {
        // Whoever wants videos needs another selection from the same folder
        val state = webDav.folderEtag(credentials, folder) + if (withVideos) VIDEO_MARK else ""
        if (folderDao.etag(folder) == state) {
            return
        }
        val allImages = VideoChoice.of(webDav.pictures(credentials, folder), withVideos)
        val remoteImages = if (isLimited) allImages.latest(MAX_LIMITED_PHOTOS) else allImages
        val localEtags = photoDao.inFolder(folder).associate { it.remotePath to it.etag }
        val remotePaths = remoteImages.map { it.path }.toSet()
        for (path in localEtags.keys - remotePaths) {
            photoDao.delete(path)
            report.removed++
        }
        val changed = remoteImages.filter { localEtags[it.path] != it.etag }
        val isComplete = importAll(credentials, folder, changed, report, onProgress)
        // An incomplete folder keeps its old etag and is therefore listed again by the next sync
        if (isComplete) {
            folderDao.upsert(FolderEntity(folder, state))
        }
    }

    /** Returns whether every image has arrived. A lost connection ends the run early. */
    private suspend fun importAll(
        credentials: FrameCredentials,
        folder: String,
        images: List<RemotePicture>,
        report: SyncReport.Builder,
        onProgress: (SyncProgress) -> Unit,
    ): Boolean {
        var isComplete = true
        var failuresInARow = 0
        images.forEachIndexed { index, image ->
            onProgress(SyncProgress(folder, index, images.size))
            if (image.isVideo && !files.hasSpaceForVideo(image.size ?: 0L)) {
                return@forEachIndexed
            }
            try {
                photoDao.upsert(importer.import(credentials, folder, image))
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
        if (size <= count) this else sortedByDescending { it.lastModified }.take(count)

    private companion object {
        const val MAX_LIMITED_PHOTOS = 500
        const val MAX_FAILURES_IN_A_ROW = 3
        const val VIDEO_MARK = "+videos"
    }
}

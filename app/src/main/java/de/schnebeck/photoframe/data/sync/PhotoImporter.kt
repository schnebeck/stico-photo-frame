// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import androidx.exifinterface.media.ExifInterface
import de.schnebeck.photoframe.data.db.PhotoEntity
import de.schnebeck.photoframe.data.image.ImageProcessor
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.image.VideoReader
import de.schnebeck.photoframe.data.metadata.ExifDate
import de.schnebeck.photoframe.data.metadata.XmpCaptionParser
import de.schnebeck.photoframe.data.metadata.XmpExtractor
import de.schnebeck.photoframe.data.webdav.RemotePicture
import de.schnebeck.photoframe.data.webdav.WebDavClient
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** Brings one remote photo or video into the local cache, together with its metadata. */
class PhotoImporter(
    private val webDav: WebDavClient,
    private val files: PhotoFiles,
    private val processor: ImageProcessor,
    private val captionParser: XmpCaptionParser,
    private val videos: VideoReader,
) {
    suspend fun import(credentials: FrameCredentials, folder: String, image: RemotePicture): PhotoEntity {
        files.requireSpace()
        if (image.isVideo) {
            return importVideo(credentials, folder, image)
        }
        return files.withDownloadFile { original ->
            webDav.download(credentials, image.path, original)
            runInterruptible(Dispatchers.Default) { describe(folder, image, original) }
        }
    }

    private suspend fun importVideo(credentials: FrameCredentials, folder: String, video: RemotePicture): PhotoEntity =
        files.withDownloadFile { original ->
            webDav.download(credentials, video.path, original, VideoChoice.MAX_VIDEO_BYTES)
            runInterruptible(Dispatchers.Default) { describeVideo(folder, video, original) }
        }

    /** The first picture is stored like a photo. The video itself stays as it is. */
    private fun describeVideo(folder: String, video: RemotePicture, original: File): PhotoEntity {
        val facts = videos.read(original) ?: return unusable(folder, video)
        val caption = XmpExtractor.extract(original)?.let(captionParser::parse)
        val name = files.nameFor(video.path, video.etag)
        val still = processor.process(facts.still, files.file(name))
        val videoName = files.videoNameFor(name)
        if (!original.renameTo(files.file(videoName))) {
            throw IOException("Video cannot be stored")
        }
        return unusable(folder, video).copy(
            fileName = name,
            caption = caption,
            takenAt = facts.takenAt?.toString(),
            width = still.width,
            height = still.height,
            orientation = PhotoOrientation.of(still.width, still.height).name,
            videoName = videoName,
            videoMillis = facts.millis,
            hasSound = facts.hasSound,
        )
    }

    /** Entry of a file that is not downloaded again and not shown. */
    private fun unusable(folder: String, file: RemotePicture) = PhotoEntity(
        remotePath = file.path,
        folder = folder,
        etag = file.etag,
        lastModifiedMillis = file.lastModified?.toEpochMilli(),
        fileName = null,
        caption = null,
        takenAt = null,
        width = 0,
        height = 0,
        orientation = PhotoOrientation.of(0, 0).name,
        lumaLow = null,
        lumaHigh = null,
        saturation = null,
    )

    /** An image that cannot be decoded is recorded without a file and not downloaded again. */
    private fun describe(folder: String, image: RemotePicture, original: File): PhotoEntity {
        val exif = readExif(original)
        val name = files.nameFor(image.path, image.etag)
        val processed = processor.process(original, exif, files.file(name))
        val width = processed?.width ?: 0
        val height = processed?.height ?: 0
        return PhotoEntity(
            remotePath = image.path,
            folder = folder,
            etag = image.etag,
            lastModifiedMillis = image.lastModified?.toEpochMilli(),
            fileName = name.takeIf { processed != null },
            caption = XmpExtractor.extract(original)?.let(captionParser::parse),
            takenAt = exif?.let(ExifDate::read)?.toString(),
            width = width,
            height = height,
            orientation = PhotoOrientation.of(width, height).name,
            lumaLow = processed?.stats?.lumaLow,
            lumaHigh = processed?.stats?.lumaHigh,
            saturation = processed?.stats?.saturation,
        )
    }

    private fun readExif(file: File): ExifInterface? = try {
        ExifInterface(file)
    } catch (_: IOException) {
        null
    }
}

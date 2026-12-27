// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import androidx.exifinterface.media.ExifInterface
import de.schnebeck.photoframe.data.db.PhotoEntity
import de.schnebeck.photoframe.data.image.ImageProcessor
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.metadata.ExifDate
import de.schnebeck.photoframe.data.metadata.XmpCaptionParser
import de.schnebeck.photoframe.data.metadata.XmpExtractor
import de.schnebeck.photoframe.data.webdav.RemoteImage
import de.schnebeck.photoframe.data.webdav.WebDavClient
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** Brings one remote image into the local cache, together with its metadata. */
class PhotoImporter(
    private val webDav: WebDavClient,
    private val files: PhotoFiles,
    private val processor: ImageProcessor,
    private val captionParser: XmpCaptionParser,
) {
    suspend fun import(credentials: FrameCredentials, folder: String, image: RemoteImage): PhotoEntity {
        files.requireSpace()
        return files.withDownloadFile { original ->
            webDav.download(credentials, image.path, original)
            runInterruptible(Dispatchers.Default) { describe(folder, image, original) }
        }
    }

    /** An image that cannot be decoded is recorded without a file and not downloaded again. */
    private fun describe(folder: String, image: RemoteImage, original: File): PhotoEntity {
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

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.image

import android.content.Context
import de.schnebeck.photoframe.data.db.PhotoEntity
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Too little space on the device to store another picture. */
class StorageFullException : IOException("Not enough free storage")

/**
 * Directory with the scaled pictures and the videos. It lies in the app's files and not in the system cache,
 * because the system may empty that one while the frame is offline.
 */
class PhotoFiles(context: Context) {
    private val directory = File(context.noBackupFilesDir, "photos")
    private val downloads = File(context.cacheDir, "downloads")

    fun file(name: String): File = File(directory, name)

    /** Name that changes with the content, so that no other cache serves an outdated picture. */
    fun nameFor(remotePath: String, etag: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$remotePath\n$etag".toByteArray())
        return digest.take(NAME_BYTES).joinToString("") { "%02x".format(it) } + ".jpg"
    }

    /** Name of the video that belongs to the [picture]. */
    fun videoNameFor(picture: String): String = picture.substringBeforeLast('.') + ".video"

    /** A video must leave enough space for the photos of the coming years. */
    fun hasSpaceForVideo(bytes: Long): Boolean {
        directory.mkdirs()
        return directory.usableSpace - bytes >= MIN_FREE_BESIDE_VIDEOS
    }

    /**
     * Bytes that are missing if a folder with subfolders wants to store [bytes] more. It leaves room for the
     * other folders and for what the participants send.
     */
    fun lackingForArchive(bytes: Long): Long {
        directory.mkdirs()
        return bytes + MIN_FREE_BESIDE_ARCHIVE - directory.usableSpace
    }

    /** Storage of a photo, together with its video if it has one. */
    fun sizeOf(photo: PhotoEntity): Long = filesOf(photo).sumOf { it.length() }

    fun delete(photo: PhotoEntity) = filesOf(photo).forEach { it.delete() }

    private fun filesOf(photo: PhotoEntity): List<File> = listOfNotNull(photo.fileName, photo.videoName).map(::file)

    /** Runs [block] with a temporary file that is deleted afterwards. */
    suspend fun <T> withDownloadFile(block: suspend (File) -> T): T {
        downloads.mkdirs()
        val file = File.createTempFile("photo", null, downloads)
        try {
            return block(file)
        } finally {
            file.delete()
        }
    }

    fun requireSpace() {
        directory.mkdirs()
        if (directory.usableSpace < MIN_FREE_BYTES) {
            throw StorageFullException()
        }
    }

    /** Removes interrupted downloads and everything that is not in [names]. */
    fun retainOnly(names: Set<String>) {
        downloads.listFiles()?.forEach { it.delete() }
        directory.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }

    private companion object {
        const val NAME_BYTES = 16
        const val MIN_FREE_BYTES = 200L * 1024L * 1024L
        const val MIN_FREE_BESIDE_VIDEOS = 1024L * 1024L * 1024L
        const val MIN_FREE_BESIDE_ARCHIVE = 2L * 1024L * 1024L * 1024L
    }
}

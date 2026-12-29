// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.webdav.RemotePicture

/**
 * Chooses the videos that are worth their space. The latest ones come first, until those of a folder have
 * reached a size together; older ones stay in the cloud.
 */
object VideoChoice {
    private const val MEGABYTE = 1024L * 1024L

    /** About a minute from a phone in the best quality. */
    const val MAX_VIDEO_BYTES = 400L * MEGABYTE
    const val MAX_FOLDER_BYTES = 2_048L * MEGABYTE

    /** [files] are photos and videos of one folder. */
    fun of(files: List<RemotePicture>, withVideos: Boolean): List<RemotePicture> {
        val (videos, photos) = files.partition { it.isVideo }
        if (!withVideos) {
            return photos
        }
        val names = photos.map { nameOf(it) }.toSet()
        var total = 0L
        val chosen = videos
            .filter { nameOf(it) !in names }
            .filter { (it.size ?: Long.MAX_VALUE) <= MAX_VIDEO_BYTES }
            .sortedByDescending { it.lastModified }
            .takeWhile { video ->
                total += video.size ?: 0L
                total <= MAX_FOLDER_BYTES
            }
        // Photos arrive first, because they take less time
        return photos + chosen
    }

    /** Some phones store the moving part of a photo as a video of the same name beside it. */
    private fun nameOf(file: RemotePicture): String = file.path.substringBeforeLast('.').lowercase()
}

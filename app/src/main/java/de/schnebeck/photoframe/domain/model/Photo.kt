// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.model

import de.schnebeck.photoframe.domain.image.ImageStats
import java.io.File
import java.time.LocalDateTime
import kotlin.time.Duration

/** Orientation of the upright picture. */
enum class PhotoOrientation {
    LANDSCAPE,
    PORTRAIT,
    SQUARE,
    ;

    companion object {
        fun of(width: Int, height: Int): PhotoOrientation = when {
            width > height -> LANDSCAPE
            width < height -> PORTRAIT
            else -> SQUARE
        }
    }
}

/** A video on the device. It always begins without sound. */
data class VideoClip(
    val file: File,
    val duration: Duration,
    /** Whether there is anything to hear. */
    val hasSound: Boolean,
)

/** A picture in the local cache with everything known about it. */
data class Photo(
    /** Path in the Nextcloud, unique per account. */
    val id: String,
    val folder: String,
    /** The picture; of a video, the first one. */
    val file: File,
    val caption: String?,
    val takenAt: LocalDateTime?,
    val orientation: PhotoOrientation,
    val stats: ImageStats?,
    /** Marked with a heart on this device. */
    val isFavorite: Boolean = false,
    /** Left out of the slideshow on this device. */
    val isHidden: Boolean = false,
    /** Null for a photo. */
    val video: VideoClip? = null,
)

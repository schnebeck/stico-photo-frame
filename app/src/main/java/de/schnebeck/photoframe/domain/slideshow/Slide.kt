// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.VideoClip

/** What is on the display at one time: a single photo or a pair of portraits. */
data class Slide(val photos: List<Photo>) {
    val id: String
        get() = photos.joinToString("|") { it.file.name }

    /** Null for photos. */
    val video: VideoClip?
        get() = photos.first().video
}

/** Where a slide stands in its round of [count] slides; [number] counts from 1. */
data class RoundPlace(val slideId: String, val number: Int, val count: Int)

/** Slow camera movement over a slide; offsets are shares of the picture size. */
data class KenBurnsMotion(
    val startScale: Float,
    val endScale: Float,
    val startOffsetX: Float,
    val startOffsetY: Float,
    val endOffsetX: Float,
    val endOffsetY: Float,
) {
    companion object {
        val NONE = KenBurnsMotion(1f, 1f, 0f, 0f, 0f, 0f)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.VideoMode
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long a video plays without sound before the slideshow goes on. */
object VideoTime {
    private const val MAX_RUNS = 3
    private val beginning = SlideshowSettings.VIDEO_BEGINNING_SECONDS.seconds

    /**
     * A long video ends early unless [mode] asks for all of it. A very short one would be gone before
     * anybody looks up. It runs again as long as the time of a [photo] allows.
     */
    fun quiet(video: Duration, photo: Duration, mode: VideoMode): Duration {
        val wanted = minOf(photo, beginning)
        if (video >= wanted) {
            return if (mode == VideoMode.WHOLE) video else minOf(video, beginning)
        }
        val runs = (wanted / video).toInt().coerceIn(1, MAX_RUNS)
        return video * runs
    }
}

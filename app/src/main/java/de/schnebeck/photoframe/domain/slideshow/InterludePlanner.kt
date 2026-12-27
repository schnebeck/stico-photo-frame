// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

/** Decides which page follows a photo. The intervals count from the start of the frame. */
class InterludePlanner(private val time: TimeSource = TimeSource.Monotonic) {
    private val lastShown = Interlude.entries.associateWith { time.markNow() }.toMutableMap()
    private var photosSincePage = 0

    /**
     * To be asked at the end of each photo. Returns the page that is due and [available], or null.
     * If several are due, the rarest one comes first; the others wait for some more photos.
     */
    fun next(settings: InterludeSettings, available: Set<Interlude>): Interlude? {
        photosSincePage++
        if (photosSincePage < MIN_PHOTOS_BETWEEN) {
            return null
        }
        return available
            .filter { settings.isAutomatic(it) && isDue(it, settings) }
            .maxByOrNull { settings.minutes(it) }
    }

    /** Also counts for a page somebody has opened: what has just been read need not come again. */
    fun onShown(kind: Interlude) {
        lastShown[kind] = time.markNow()
        photosSincePage = 0
    }

    private fun isDue(kind: Interlude, settings: InterludeSettings): Boolean =
        lastShown.getValue(kind).elapsedNow() >= settings.minutes(kind).minutes

    private companion object {
        /** The frame shows photos in the first place, so no page follows another one at once. */
        const val MIN_PHOTOS_BETWEEN = 2
    }
}

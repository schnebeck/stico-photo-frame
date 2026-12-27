// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import android.os.SystemClock

/** Knows which notes are on display, and whether a tap can mean that somebody has read them. */
class NoteReader(private val clock: () -> Long = SystemClock::uptimeMillis) {
    private var shown = emptySet<String>()
    private var shownSince = 0L

    /** Each change on the display starts the time to read again. A dark display shows nothing. */
    fun onShown(keys: Set<String>) {
        if (keys != shown) {
            shown = keys
            shownSince = clock()
        }
    }

    /**
     * Keys of the notes that a tap confirms now. A tap that was meant for the photo below, or the
     * second one of an unsteady hand, comes too early and confirms nothing.
     */
    fun confirmed(): Set<String> = if (clock() - shownSince >= READING_MILLIS) shown else emptySet()

    companion object {
        const val READING_MILLIS = 2_000L
    }
}

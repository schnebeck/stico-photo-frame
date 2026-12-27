// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NoteReaderTest {
    private var now = 1_000L
    private val reader = NoteReader { now }

    @Test
    fun `only notes that somebody can have read are confirmed`() {
        reader.onShown(setOf("a"))
        now += NoteReader.READING_MILLIS - 1
        assertEquals(emptySet<String>(), reader.confirmed())
        now += 1
        assertEquals(setOf("a"), reader.confirmed())
    }

    @Test
    fun `a further note on the display starts the time again`() {
        reader.onShown(setOf("a"))
        now += NoteReader.READING_MILLIS
        reader.onShown(setOf("a"))
        assertEquals(setOf("a"), reader.confirmed())
        reader.onShown(setOf("a", "b"))
        assertEquals(emptySet<String>(), reader.confirmed())
    }

    @Test
    fun `the tap that lights up a dark display confirms nothing`() {
        reader.onShown(emptySet())
        now += 100_000
        assertEquals(emptySet<String>(), reader.confirmed())
        reader.onShown(setOf("a"))
        now += 300
        assertEquals(emptySet<String>(), reader.confirmed())
    }
}

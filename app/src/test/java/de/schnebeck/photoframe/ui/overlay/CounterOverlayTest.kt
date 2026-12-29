// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CounterOverlayTest {
    @Test
    fun `both spaces around the slash are narrow and all others keep their width`() {
        val text = "Photo 12\u202F/\u202F348"
        val counter = withNarrowSpaces(text)
        assertEquals(text, counter.text)
        assertEquals(listOf(8 to 9, 10 to 11), counter.spanStyles.map { it.start to it.end })
    }
}

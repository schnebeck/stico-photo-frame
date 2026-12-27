// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QuotePaceTest {
    @Test
    fun `a single dash stays with the word before it`() {
        assertEquals(listOf("One", "word \u2013", "more."), QuotePace.words("One word \u2013 more."))
        assertEquals(listOf("\u2013", "Start"), QuotePace.words("\u2013 Start"))
        assertEquals(emptyList<String>(), QuotePace.words(""))
    }

    @Test
    fun `long words and ends of sentences take longer`() {
        assertTrue(QuotePace.durationOf("extraordinary") > QuotePace.durationOf("a"))
        assertTrue(QuotePace.durationOf("end.") > QuotePace.durationOf("end,"))
        assertTrue(QuotePace.durationOf("end,") > QuotePace.durationOf("ends"))
        assertTrue(QuotePace.durationOf("end.\u201C") > QuotePace.durationOf("ending"))
    }
}

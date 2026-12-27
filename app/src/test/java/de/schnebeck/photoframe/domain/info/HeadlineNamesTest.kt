// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HeadlineNamesTest {
    @Test
    fun `the name before a colon comes first`() {
        assertEquals("Ann Lee", HeadlineNames.candidates("Ann Lee: Back on Stage").first())
        assertEquals("Pink", HeadlineNames.candidates("Pink: \u00BBI was wrong\u00AB").first())
    }

    @Test
    fun `names are found in the middle of a sentence`() {
        val pair = HeadlineNames.candidates("wie Ann Lee und Paul van Berg heiraten")
        assertEquals(listOf("Ann Lee", "Paul van Berg"), pair.filter { it in setOf("Ann Lee", "Paul van Berg") })
        // The noun in front belongs to the series in German
        assertTrue("Ann Lee" in HeadlineNames.candidates("wenn Schauspielerin Ann Lee kocht"))
    }

    @Test
    fun `no name means no question`() {
        assertTrue(HeadlineNames.candidates("so wird das wetter").isEmpty())
        assertTrue(HeadlineNames.candidates("a|b: x").isEmpty())
    }
}

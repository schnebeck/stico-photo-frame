// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MarkerStrokeTest {
    @Test
    fun `every stroke covers the number and hardly leaves its day`() {
        repeat(500) { seed ->
            val outline = MarkerStroke(seed).firstPass
            val upper = outline.take(outline.size / 2)
            val lower = outline.drop(outline.size / 2)
            assertTrue(upper.maxOf { it.y } < 0.3f && lower.minOf { it.y } > 0.7f, "seed $seed: $outline")
            assertTrue(outline.all { it.x in -0.2f..1.2f && it.y in 0f..1f }, "seed $seed: $outline")
        }
    }

    @Test
    fun `days have different strokes that stay the same`() {
        assertEquals(MarkerStroke(7).firstPass, MarkerStroke(7).firstPass)
        assertEquals(50, List(50) { MarkerStroke(it).firstPass }.toSet().size)
    }
}

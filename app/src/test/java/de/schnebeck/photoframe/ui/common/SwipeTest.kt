// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.ui.geometry.Offset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SwipeTest {
    private fun movement(x: Float, y: Float) = Movement.of(x, y, distance = 100f)

    @Test
    fun `a finger that slips a little still taps`() {
        assertNull(movement(0f, 0f))
        assertNull(movement(-99f, 0f))
        assertNull(movement(60f, -49f))
    }

    @Test
    fun `to the left comes the next one, to the right the one before`() {
        assertEquals(Movement.Along(Swipe.FORWARD), movement(-100f, 20f))
        assertEquals(Movement.Along(Swipe.BACK), movement(100f, -50f))
        // A quick finger is far away with its first report
        assertEquals(Movement.Along(Swipe.FORWARD), movement(-400f, 120f))
    }

    @Test
    fun `a finger on its way up, down or across does not swipe`() {
        assertEquals(Movement.Other, movement(0f, 50f))
        assertEquals(Movement.Other, movement(-90f, -60f))
        assertEquals(Movement.Other, movement(200f, 150f))
    }

    @Test
    fun `on the upright axis up brings the next one and down the one before`() {
        fun upright(x: Float, y: Float) = SwipeAxis.UPRIGHT.movement(Offset(x, y), distance = 100f)
        assertEquals(Movement.Along(Swipe.FORWARD), upright(20f, -100f))
        assertEquals(Movement.Along(Swipe.BACK), upright(-50f, 100f))
        assertEquals(Movement.Other, upright(100f, 20f))
        assertNull(upright(-49f, 60f))
    }

    @Test
    fun `one finger never swipes along both axes`() {
        for (x in -300..300 step 25) {
            for (y in -300..300 step 25) {
                val movements = SwipeAxis.entries.map { it.movement(Offset(x.toFloat(), y.toFloat()), distance = 100f) }
                assertTrue(movements.count { it is Movement.Along } <= 1, "$x, $y")
            }
        }
    }

    @Test
    fun `a swipe ends at both ends of a list`() {
        val parts = listOf("a", "b")
        assertEquals("b", parts.beside("a", Swipe.FORWARD))
        assertEquals("a", parts.beside("b", Swipe.BACK))
        assertNull(parts.beside("b", Swipe.FORWARD))
        assertNull(parts.beside("a", Swipe.BACK))
        assertNull(parts.beside("unknown", Swipe.FORWARD))
    }
}

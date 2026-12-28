// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PageAreaTest {
    private val display = PageArea(0f, 0f, 1280f, 800f)

    @Test
    fun `an area is as large as the format allows and stands in the middle`() {
        assertEquals(PageArea(240f, 0f, 800f, 800f), display.fit(1f))
        assertEquals(PageArea(0f, 80f, 1280f, 640f), display.fit(2f))
        assertEquals(PageArea(10f, 10f, 1260f, 780f), display.inset(10f))
    }

    @Test
    fun `a pair shares the width evenly or by format`() {
        val even = photoAreas(listOf(0.5f, 0.5f), display, gap = 80f, sharesByRatio = false)
        assertEquals(listOf(PageArea(100f, 0f, 400f, 800f), PageArea(780f, 0f, 400f, 800f)), even)
        assertEquals(PageArea(100f, 0f, 1080f, 800f), even.bounds())
        val page = PageArea(0f, 0f, 300f, 100f)
        val fitting = photoAreas(listOf(2f, 1f), page, gap = 0f, sharesByRatio = true)
        assertEquals(listOf(PageArea(0f, 0f, 200f, 100f), PageArea(200f, 0f, 100f, 100f)), fitting)
    }

    @Test
    fun `at first nothing moves, and in the end the photo stands in its space`() {
        val photo = PageArea(100f, 0f, 1080f, 720f)
        val space = PageArea(340f, 20f, 600f, 400f)
        val shift = AreaShift(photo, space)
        assertEquals(listOf(1f, 0f, 0f), listOf(shift.scale(0f), shift.left(0f), shift.top(0f)))
        val target = shift.moved(photo)
        assertEquals(space.left, target.left, TOLERANCE)
        assertEquals(space.top, target.top, TOLERANCE)
        assertEquals(space.width, target.width, TOLERANCE)
        assertEquals(space.height, target.height, TOLERANCE)
    }

    @Test
    fun `on the way every edge moves evenly`() {
        val photo = PageArea(200f, 100f, 600f, 600f)
        val shift = AreaShift(photo, PageArea(500f, 0f, 200f, 200f))
        // Half of the way for the left edge from 200 to 500 and for the right one from 800 to 700
        assertEquals(350f, shift.left(HALF) + photo.left * shift.scale(HALF), TOLERANCE)
        assertEquals(750f, shift.left(HALF) + (photo.left + photo.width) * shift.scale(HALF), TOLERANCE)
        assertEquals(50f, shift.top(HALF) + photo.top * shift.scale(HALF), TOLERANCE)
    }

    @Test
    fun `between two areas every edge moves evenly, too`() {
        val start = PageArea(200f, 100f, 600f, 400f)
        val end = PageArea(0f, 200f, 100f, 200f)
        assertEquals(start, start.towards(end, 0f))
        assertEquals(PageArea(100f, 150f, 350f, 300f), start.towards(end, HALF))
        assertEquals(end, start.towards(end, 1f))
    }

    private companion object {
        const val TOLERANCE = 0.01f
        const val HALF = 0.5f
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import kotlin.time.Duration.Companion.seconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageTouchesTest {
    private var now = 1_000L

    @Test
    fun `the first touch on a picture only brings the menu`() {
        val touches = PageTouches(startsWithMenu = false) { now }
        assertFalse(touches.hasMenu)
        assertFalse(touches.onTouch())
        assertTrue(touches.hasMenu)
        now += GUARD_MILLIS - 1
        assertFalse(touches.onTouch())
        now += 1
        assertTrue(touches.onTouch())
        assertEquals(2, touches.count)
        touches.hideMenu()
        assertFalse(touches.onTouch())
        assertTrue(touches.hasMenu)
    }

    @Test
    fun `a page with buttons ignores the second tap of an unsteady hand`() {
        val touches = PageTouches(startsWithMenu = true) { now }
        assertFalse(touches.onTouch())
        assertEquals(0, touches.count)
        now += GUARD_MILLIS
        assertTrue(touches.onTouch())
    }

    @Test
    fun `only pages opened by a hand start with their buttons`() {
        assertTrue(OpenPage(FramePage.Overview).startsWithMenu)
        assertFalse(OpenPage(FramePage.Overview, isAutomatic = true).startsWithMenu)
        assertFalse(OpenPage(FramePage.Quote).startsWithMenu)
    }

    @Test
    fun `notes have neither an end nor a menu that goes away`() {
        val notes = OpenPage(FramePage.Notes)
        assertNull(notes.openTime(20.seconds, isTouched = true))
        assertNull(notes.menuTime)
        assertNotNull(OpenPage(FramePage.Quote).menuTime)
        assertEquals(20.seconds, OpenPage(FramePage.News(), isAutomatic = true).openTime(20.seconds, isTouched = false))
        assertEquals(60.seconds, OpenPage(FramePage.News()).openTime(20.seconds, isTouched = false))
    }
}

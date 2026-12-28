// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.ui.common.Swipe
import kotlin.time.Duration.Companion.seconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageTouchesTest {
    private var now = 1_000L
    private val settings = InterludeSettings(pageSeconds = 20, newsSeconds = 10)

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
    fun `a swipe turns a picture without bringing the menu`() {
        val touches = PageTouches(startsWithMenu = false) { now }
        touches.onSwipe(Swipe.BACK)
        assertFalse(touches.hasMenu)
        assertEquals(Swipe.BACK, touches.swipe)
        assertEquals(1, touches.count)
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
    fun `pages opened by a hand have buttons, pictures get the controls`() {
        assertFalse(OpenPage(FramePage.Overview).isPicture)
        assertFalse(OpenPage(FramePage.Overview).canHaveControls)
        assertTrue(OpenPage(FramePage.Overview, isAutomatic = true).isPicture)
        assertTrue(OpenPage(FramePage.Overview, isAutomatic = true).canHaveControls)
        assertTrue(OpenPage(FramePage.Quote).isPicture)
        assertFalse(OpenPage(FramePage.Photos).isPicture)
        assertTrue(OpenPage(FramePage.Photos).canHaveControls)
        // While the controls come, no touch gets through to them
        assertTrue(OpenPage.LIFT_MILLIS < GUARD_MILLIS)
    }

    @Test
    fun `notes have neither an end nor a menu that goes away`() {
        val notes = OpenPage(FramePage.Notes)
        assertNull(notes.openTime(settings, isTouched = false))
        assertNull(notes.menuTime)
        assertNotNull(OpenPage(FramePage.Quote).menuTime)
    }

    @Test
    fun `news have a time of their own as long as nobody touches them`() {
        val news = OpenPage(FramePage.News(), isAutomatic = true)
        assertEquals(10.seconds, news.openTime(settings, isTouched = false))
        assertEquals(20.seconds, news.openTime(settings, isTouched = true))
        assertEquals(20.seconds, OpenPage(FramePage.Weather, isAutomatic = true).openTime(settings, isTouched = false))
        assertEquals(60.seconds, OpenPage(FramePage.News()).openTime(settings, isTouched = false))
    }
}

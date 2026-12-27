// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.OpenPage
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PageDirectorTest {
    private val pageSeconds = InterludeSettings().pageSeconds

    private fun TestScope.director(scope: CoroutineScope = backgroundScope): PageDirector {
        val info = FrameInfo(quotes = listOf(Quote("Slow and steady.", "Someone")))
        return PageDirector(scope, flowOf(info), { InterludeSettings() }, { currentTime }) { null }
    }

    @Test
    fun `a page wished by a client is a picture without buttons`() = runTest {
        val director = director()
        assertTrue(director.openIfAvailable(Interlude.OVERVIEW))
        assertFalse(director.page.value!!.startsWithMenu)
        // Without a report there is nothing to show
        assertFalse(director.openIfAvailable(Interlude.WEATHER))
    }

    @Test
    fun `the same page opened again starts from the beginning`() = runTest {
        val director = director()
        director.open(FramePage.Overview)
        val first = director.page.value
        director.open(FramePage.Overview)
        assertNotSame(first, director.page.value)
    }

    @Test
    fun `the quote ends by itself`() = runTest {
        val director = director()
        assertTrue(director.openIfAvailable(Interlude.QUOTE))
        advanceTimeBy(pageSeconds.seconds)
        runCurrent()
        assertNull(director.page.value)
    }

    @Test
    fun `the end of the quote waits for a hand at the menu`() = runTest {
        val director = director()
        director.openIfAvailable(Interlude.QUOTE)
        advanceTimeBy((pageSeconds - 1).seconds)
        director.onTouched()
        advanceTimeBy(OpenPage.MENU_TIME - 1.seconds)
        assertNotNull(director.page.value)
        advanceTimeBy(1.seconds)
        runCurrent()
        assertNull(director.page.value)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.info.Headline
import de.schnebeck.photoframe.domain.info.NewsGroup
import de.schnebeck.photoframe.domain.info.NewsReport
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.domain.info.NewsTopic
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.OpenPage
import java.time.Instant
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PageDirectorTest {
    private val pageSeconds = InterludeSettings().pageSeconds

    private fun TestScope.director(scope: CoroutineScope = backgroundScope, news: NewsReport? = null): PageDirector {
        val info = FrameInfo(quotes = listOf(Quote("Slow and steady.", "Someone")), news = news)
        return PageDirector(scope, flowOf(info), { InterludeSettings() }, { currentTime }) { null }
    }

    @Test
    fun `a page wished by a client is a picture without buttons`() = runTest {
        val director = director()
        assertTrue(director.openIfAvailable(Interlude.OVERVIEW))
        assertTrue(director.page.value!!.isPicture)
        // Without a report there is nothing to show
        assertFalse(director.openIfAvailable(Interlude.WEATHER))
    }

    private fun report(): NewsReport {
        val now = Instant.now()
        val groups = listOf(NewsScope.HOME, NewsScope.REGION).map { scope ->
            NewsGroup(scope, NewsTopic.POLITICS, listOf(Headline("Text", now.epochSecond, "Source")))
        }
        return NewsReport(groups, state = null, fetchedAt = now)
    }

    @Test
    fun `the parts of the news follow one another`() = runTest {
        val director = director(news = report())
        assertTrue(director.openIfAvailable(Interlude.NEWS))
        val shown = List(3) {
            val open = director.page.value
            director.onTimeOver()
            open?.page
        }
        assertEquals(listOf(FramePage.News(NewsScope.REGION), FramePage.News(NewsScope.HOME), null), shown)
        assertFalse(director().openIfAvailable(Interlude.NEWS))
    }

    @Test
    fun `a touched page has no successor`() = runTest {
        val director = director(news = report())
        director.openIfAvailable(Interlude.NEWS)
        director.onTouched()
        director.onTimeOver()
        assertNull(director.page.value)
        // A page somebody has opened leads nowhere by itself
        director.open(FramePage.News())
        director.onTimeOver()
        assertNull(director.page.value)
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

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
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.domain.slideshow.PlaylistInput
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.pages.FramePage
import java.io.File
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LeafingTest {
    private val queue = PhotoQueue(seed = 1).apply {
        val photos = listOf("a", "b", "c", "d").map(::photo)
        onInput(PlaylistInput(photos, folder = null, shuffle = false, pairPortraits = false))
        next()
    }

    private fun photo(id: String) = Photo(
        id = id,
        folder = "/A",
        file = File("$id.jpg"),
        caption = null,
        takenAt = null,
        orientation = PhotoOrientation.LANDSCAPE,
        stats = null,
    )

    private fun news(): NewsReport {
        val now = Instant.now()
        val groups = listOf(NewsScope.HOME, NewsScope.WORLD).map { scope ->
            NewsGroup(scope, NewsTopic.POLITICS, listOf(Headline("Text", now.epochSecond, "Source")))
        }
        return NewsReport(groups, state = null, fetchedAt = now)
    }

    private fun TestScope.director() =
        PageDirector(this, flowOf(FrameInfo(news = news())), { InterludeSettings() }, { currentTime }) { null }

    private suspend fun shown(): String? = queue.current.first()?.photos?.first()?.id

    @Test
    fun `a swipe on a large photo leads to the next large photo`() = runTest {
        val pages = director()
        val leafing = Leafing(this, queue, pages)
        leafing.onSwipe(Swipe.FORWARD, hasControls = false)
        assertEquals("c", shown())
        assertEquals(Swipe.FORWARD, queue.swipe)
        assertNull(pages.page.value)
        leafing.onSwipe(Swipe.BACK, hasControls = false)
        assertEquals("b", shown())
        // In time, the photos change without the movement of a hand
        queue.next()
        assertNull(queue.swipe)
    }

    @Test
    fun `controls stay during a swipe and come with a button`() = runTest {
        val pages = director()
        val leafing = Leafing(this, queue, pages)
        leafing.onBrowse(isForward = true)
        assertEquals("c", shown())
        assertEquals(Swipe.FORWARD, queue.swipe)
        assertEquals(FramePage.Photos, pages.page.value?.page)
        leafing.onSwipe(Swipe.FORWARD, hasControls = true)
        assertEquals("d", shown())
        assertEquals(FramePage.Photos, pages.page.value?.page)
    }

    @Test
    fun `a page among the photos is turned like one of them, part by part`() = runTest {
        val pages = director()
        val leafing = Leafing(this, queue, pages)
        pages.openIfAvailable(Interlude.NEWS)
        leafing.prepareBelowPage()
        advanceUntilIdle()
        assertEquals("c", shown())
        leafing.onSwipe(Swipe.FORWARD, hasControls = false)
        assertEquals(FramePage.News(NewsScope.WORLD), pages.page.value?.page)
        leafing.onSwipe(Swipe.BACK, hasControls = false)
        assertEquals(FramePage.News(NewsScope.HOME), pages.page.value?.page)
        leafing.onSwipe(Swipe.FORWARD, hasControls = false)
        leafing.onSwipe(Swipe.FORWARD, hasControls = false)
        assertNull(pages.page.value)
        assertEquals("c", shown())
    }

    @Test
    fun `the way back from such a page leads to the photo before it`() = runTest {
        val pages = director()
        val leafing = Leafing(this, queue, pages)
        pages.openIfAvailable(Interlude.OVERVIEW)
        leafing.prepareBelowPage()
        // The next photo has not been put below the page yet, and will not be any more
        leafing.onSwipe(Swipe.BACK, hasControls = false)
        advanceUntilIdle()
        assertEquals("b", shown())
        assertNull(pages.page.value)
    }

    @Test
    fun `controls around a page lead to the photos beside it`() = runTest {
        val pages = director()
        val leafing = Leafing(this, queue, pages)
        pages.openIfAvailable(Interlude.NEWS)
        leafing.onSwipe(Swipe.FORWARD, hasControls = true)
        assertEquals("c", shown())
        assertEquals(FramePage.Photos, pages.page.value?.page)
    }
}

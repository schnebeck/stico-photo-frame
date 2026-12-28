// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.domain.slideshow.PlaylistInput
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.ui.common.Swipe
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PhotoQueueTest {
    private val photos = listOf("a", "b", "c", "d").map(::photo)
    private val queue = PhotoQueue(seed = 1)

    @BeforeEach
    fun fill() {
        queue.onInput(PlaylistInput(photos, folder = null, shuffle = false, pairPortraits = false))
        queue.next()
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

    private fun current(): Photo? = runBlocking { queue.current.first()?.photos?.first() }

    private fun neighbours(isCovered: Boolean): List<Photo?> = runBlocking {
        val around = queue.surroundings(flowOf(isCovered)).first()
        assertEquals(current(), around.current?.photos?.first())
        assertEquals(isCovered, around.isCovered)
        listOf(around.previous, around.next).map { it?.photos?.first() }
    }

    private val a = photos[0]
    private val b = photos[1]
    private val c = photos[2]

    @Test
    fun `a photo stands between its neighbours`() {
        assertEquals(b, current())
        assertEquals(listOf(a, c), neighbours(isCovered = false))
        queue.browse(Swipe.FORWARD, isCovered = false)
        assertEquals(c, current())
        queue.browse(Swipe.BACK, isCovered = false)
        assertEquals(b, current())
    }

    @Test
    fun `a page that comes by itself stands before the photo that waits below it`() {
        // The page appears after b, and c is prepared below it
        queue.prepareNext(isCovered = true)
        assertEquals(listOf(b, c), neighbours(isCovered = true))
        queue.browse(Swipe.FORWARD, isCovered = true)
        assertEquals(c, current())
    }

    @Test
    fun `the way back from such a page leads to the photo before it`() {
        queue.prepareNext(isCovered = true)
        queue.browse(Swipe.BACK, isCovered = true)
        assertEquals(b, current())
    }

    @Test
    fun `a page opened above a photo stands behind it`() {
        assertEquals(listOf(b, c), neighbours(isCovered = true))
        queue.browse(Swipe.BACK, isCovered = true)
        assertEquals(b, current())
        queue.browse(Swipe.FORWARD, isCovered = true)
        assertEquals(c, current())
    }

    @Test
    fun `once a photo has been seen it does not wait any more`() {
        queue.prepareNext(isCovered = true)
        queue.onUncovered()
        assertEquals(listOf(c, photos[3]), neighbours(isCovered = true))
        // A page that is gone before the photo is ready has nothing below it
        queue.prepareNext(isCovered = false)
        assertEquals(listOf(photos[3], a), neighbours(isCovered = true))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `the number changes together with the photo on display`() = runTest(UnconfinedTestDispatcher()) {
        val shown = MutableStateFlow<String?>("b.jpg")
        val places = mutableListOf<RoundPlace?>()
        queue.placeOf(shown).onEach(places::add).launchIn(backgroundScope)
        assertEquals(listOf(RoundPlace("b.jpg", 2, 4)), places)
        // The next photo is still loading
        queue.next()
        assertEquals(1, places.size)
        shown.value = "c.jpg"
        assertEquals(RoundPlace("c.jpg", 3, 4), places.last())
        // A photo less makes the round shorter at once
        queue.onInput(PlaylistInput(photos - a, folder = null, shuffle = false, pairPortraits = false))
        assertEquals(RoundPlace("c.jpg", 2, 3), places.last())
        queue.wish(photo("wished"))
        assertEquals(null, places.last())
        shown.value = "wished.jpg"
        queue.next()
        assertEquals(null, places.last())
        shown.value = "d.jpg"
        assertEquals(RoundPlace("d.jpg", 3, 3), places.last())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `whoever shows the new photo at once already knows the way to it`() = runTest(UnconfinedTestDispatcher()) {
        val ways = mutableListOf<Swipe?>()
        queue.current.onEach { ways += queue.swipe }.launchIn(backgroundScope)
        queue.browse(Swipe.FORWARD, isCovered = false)
        queue.browse(Swipe.BACK, isCovered = false)
        queue.next()
        assertEquals(listOf(null, Swipe.FORWARD, Swipe.BACK, null), ways)
    }

    @Test
    fun `a wished photo has the photos around it as neighbours`() {
        val wished = photo("wished")
        queue.wish(wished)
        assertEquals(wished, current())
        assertEquals(listOf(b, c), neighbours(isCovered = false))
        queue.browse(Swipe.BACK, isCovered = false)
        assertEquals(b, current())
        queue.wish(wished)
        queue.browse(Swipe.FORWARD, isCovered = false)
        assertEquals(c, current())
    }
}

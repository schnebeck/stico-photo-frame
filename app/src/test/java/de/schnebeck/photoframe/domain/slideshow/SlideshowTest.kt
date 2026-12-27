// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import java.io.File
import kotlin.math.abs
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SlideshowTest {
    private fun photo(id: String, isPortrait: Boolean = false, folder: String = "/A") = Photo(
        id = id,
        folder = folder,
        file = File("$id.jpg"),
        caption = null,
        takenAt = null,
        orientation = if (isPortrait) PhotoOrientation.PORTRAIT else PhotoOrientation.LANDSCAPE,
        stats = null,
    )

    private fun input(photos: List<Photo>, folder: String? = null, shuffle: Boolean = false, pairs: Boolean = false) =
        PlaylistInput(photos, folder, shuffle, pairs)

    private fun Slide.ids() = photos.map { it.id }

    @Test
    fun `portraits are joined to pairs, a last single one stays alone`() {
        val photos = listOf(
            photo("p1", true), photo("l1"), photo("p2", true), photo("l2"), photo("p3", true),
        )
        val slides = SlidePlanner.slides(photos, pairPortraits = true).map { it.ids() }
        assertEquals(listOf(listOf("p1", "p2"), listOf("l1"), listOf("l2"), listOf("p3")), slides)
        assertEquals(5, SlidePlanner.slides(photos, pairPortraits = false).size)
    }

    @Test
    fun `a new photo keeps the order of the others`() {
        val photos = List(20) { photo("photo$it") }
        val before = PhotoOrder(7).round(photos)
        val after = PhotoOrder(7).round(photos + photo("new"))
        assertEquals(before, after.filter { it.id != "new" })
        assertNotEquals(before, PhotoOrder(8).round(photos))
        assertNotEquals(photos, before)
    }

    /** Ids of the slides from the current one on, through as many rounds as needed. */
    private fun Playlist.run(steps: Int): List<String> =
        generateSequence(this) { it.next() }.take(steps).map { it.current!!.ids().single() }.toList()

    @Test
    fun `a shuffled round shows every photo once and repeats none soon afterwards`() {
        for (size in 2..12) {
            val photos = List(size) { photo("photo$it") }
            val seen = Playlist().with(input(photos, shuffle = true)).run(size * 30)
            seen.chunked(size).forEach { assertEquals(size, it.toSet().size) }
            val nearest = seen.indices.minOf { i ->
                val next = seen.subList(i + 1, seen.size).indexOf(seen[i])
                if (next < 0) Int.MAX_VALUE else next + 1
            }
            assertTrue(nearest > size / 3, "size $size repeats after $nearest slides")
        }
    }

    @Test
    fun `photos that arrive during a shuffled round are all shown in it`() {
        val photos = List(9) { photo("photo$it") }
        var playlist = Playlist(seed = 5)
        val seen = mutableListOf<String>()
        for (count in 1..photos.size) {
            playlist = playlist.with(input(photos.take(count), shuffle = true))
            if (count % 3 == 0) {
                seen += playlist.current!!.ids()
                playlist = playlist.next()
            }
        }
        seen += playlist.run(photos.size - seen.size)
        assertEquals(photos.map { it.id }.toSet(), seen.toSet())
        assertEquals(photos.size, seen.size)
    }

    @Test
    fun `switching to random order leaves all other photos ahead`() {
        val photos = List(6) { photo("photo$it") }
        val inOrder = Playlist(seed = 3).with(input(photos)).next().next().next()
        val shuffled = inOrder.with(input(photos, shuffle = true))
        assertEquals(inOrder.current, shuffled.current)
        assertEquals(6, shuffled.run(6).toSet().size)
    }

    @Test
    fun `runs in a circle in both directions`() {
        val playlist = Playlist().with(input(listOf(photo("a"), photo("b"), photo("c"))))
        assertEquals(listOf("c"), playlist.previous().current?.ids())
        assertEquals(listOf("a"), playlist.next().next().next().current?.ids())
        assertEquals(listOf("b"), playlist.upcoming?.ids())
    }

    @Test
    fun `stays at the photo on display when the cache changes`() {
        val a = photo("a")
        val b = photo("b")
        val atB = Playlist().with(input(listOf(a, b))).next()
        assertEquals(listOf("b"), atB.with(input(listOf(photo("0"), a, photo("aa"), b))).current?.ids())
        assertEquals(listOf("a"), atB.with(input(listOf(a))).current?.ids())
    }

    @Test
    fun `a folder limits the slides`() {
        val photos = listOf(photo("a"), photo("b", folder = "/B"))
        assertEquals(listOf("b"), Playlist().with(input(photos, folder = "/B")).current?.ids())
        assertNull(Playlist().with(input(photos, folder = "/C")).current)
        assertNull(Playlist().next().previous().current)
    }

    @Test
    fun `the camera movement stays within its limits`() {
        val planner = KenBurnsPlanner(Random(1))
        repeat(200) {
            val motion = planner.next()
            assertEquals(setOf(1.0f, 1.12f), setOf(motion.startScale, motion.endScale))
            listOf(motion.startOffsetX, motion.startOffsetY, motion.endOffsetX, motion.endOffsetY).forEach {
                assertTrue(abs(it) <= 0.0601f)
            }
        }
    }
}

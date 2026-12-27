// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Photos with a heart in the order of the slides, and the way through the slides by hand. */
class FavoritesTest {
    private fun photo(id: String, isFavorite: Boolean = false, isPortrait: Boolean = false) = Photo(
        id = id,
        folder = "/A",
        file = File("$id.jpg"),
        caption = null,
        takenAt = null,
        orientation = if (isPortrait) PhotoOrientation.PORTRAIT else PhotoOrientation.LANDSCAPE,
        stats = null,
        isFavorite = isFavorite,
    )

    private fun library(size: Int, favorites: Int) = List(size) { photo("photo$it", isFavorite = it < favorites) }

    private fun input(photos: List<Photo>, folder: String? = null, weight: Int = 3, shuffle: Boolean = true) =
        PlaylistInput(photos, folder, shuffle, pairPortraits = false, favoriteWeight = weight)

    private fun Playlist.run(steps: Int): List<String> =
        generateSequence(this) { it.next() }.take(steps).map { it.current!!.photos.single().id }.toList()

    @Test
    fun `a favourite appears as often as chosen, the others once in a round`() {
        val photos = library(size = 30, favorites = 3)
        for (weight in listOf(1, 2, 3, 5, 8)) {
            val playlist = Playlist(seed = weight).with(input(photos, weight = weight))
            val counts = playlist.run(playlist.slides.size).groupingBy { it }.eachCount()
            photos.forEach { assertEquals(if (it.isFavorite) weight else 1, counts[it.id], "$weight ${it.id}") }
        }
    }

    @Test
    fun `the same photo never follows itself, not even in a small collection`() {
        for (size in listOf(2, 3, 4, 5, 6, 8, 11, 15, 40)) {
            for (favorites in 1..minOf(size, 6)) {
                val seen = Playlist(seed = size).with(input(library(size, favorites), weight = 5)).run(size * 20)
                val repeats = seen.zipWithNext().count { (first, second) -> first == second }
                assertEquals(0, repeats, "$favorites of $size")
            }
        }
    }

    @Test
    fun `a heart does not bring the photo back at once and keeps the place in the round`() {
        val photos = library(size = 40, favorites = 0)
        val before = (1..10).fold(Playlist(seed = 9).with(input(photos))) { list, _ -> list.next() }
        val marked = before.current!!.photos.single().copy(isFavorite = true)
        val after = before.with(input(photos.map { if (it.id == marked.id) marked else it }))
        assertEquals(marked, after.current!!.photos.single())
        assertFalse(marked.id in after.run(5).drop(1))
        assertTrue(marked.id in after.run(31).drop(1))
        val unmarked = before.run(30).drop(1)
        assertEquals(unmarked, after.run(32).drop(1).filter { it != marked.id }.take(unmarked.size))
    }

    @Test
    fun `the folder with favourites shows only these, each once in a round`() {
        val playlist = Playlist(seed = 2).with(input(library(size = 12, favorites = 4), FAVORITES_FOLDER))
        assertEquals(setOf("photo0", "photo1", "photo2", "photo3"), playlist.run(4).toSet())
        assertEquals(4, playlist.slides.size)
    }

    @Test
    fun `the way back leads through the photos that were on display`() {
        val start = Playlist(seed = 4).with(input(library(size = 6, favorites = 1)))
        val steps = generateSequence(start) { it.next() }.take(start.slides.size + 3).toList()
        var back = steps.last()
        for (step in steps.dropLast(1).reversed()) {
            assertEquals(step.current, back.preceding)
            back = back.previous()
            assertEquals(step.current, back.current)
        }
    }

    @Test
    fun `the preview of the next photo is right, also at the end of a round`() {
        var playlist = Playlist(seed = 6).with(input(library(size = 5, favorites = 2)))
        repeat(40) {
            val announced = playlist.upcoming
            playlist = playlist.next()
            assertEquals(announced, playlist.current)
        }
        assertEquals(null, Playlist().with(input(library(size = 1, favorites = 0))).upcoming)
    }

    @Test
    fun `without the photo on display, the slides go on with the one after it`() {
        val photos = library(size = 6, favorites = 0)
        val atThird = Playlist().with(input(photos, shuffle = false)).next().next()
        assertEquals("photo2", atThird.current!!.photos.single().id)
        val without = atThird.with(input(photos.filter { it.id != "photo2" }, shuffle = false))
        assertEquals("photo3", without.current!!.photos.single().id)
    }

    @Test
    fun `a favourite is not paired with itself`() {
        val portrait = photo("p", isPortrait = true)
        val slides = SlidePlanner.slides(listOf(portrait, photo("a"), portrait), pairPortraits = true)
        assertEquals(3, slides.size)
        assertNotEquals(2, slides.maxOf { it.photos.size })
    }
}

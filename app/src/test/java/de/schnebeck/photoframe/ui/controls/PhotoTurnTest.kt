// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.domain.slideshow.KenBurnsMotion
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide
import de.schnebeck.photoframe.ui.slideshow.PhotoRow
import de.schnebeck.photoframe.ui.slideshow.Surroundings
import io.mockk.mockk
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PhotoTurnTest {
    private val slides = listOf("a", "b", "c", "d").map { Slide(listOf(photo(it))) }

    private fun photo(id: String) = Photo(
        id = id,
        folder = "/A",
        file = File("$id.jpg"),
        caption = null,
        takenAt = null,
        orientation = PhotoOrientation.LANDSCAPE,
        stats = null,
    )

    private fun row(index: Int, swipe: Swipe? = null, isCovered: Boolean = false): PhotoRow {
        val motion = mockk<KenBurnsMotion>()
        val loaded = LoadedSlide(slides[index], pictures = emptyList(), motion, backdrop = null, swipe)
        val around = Surroundings(slides[index], slides.getOrNull(index - 1), slides.getOrNull(index + 1), isCovered)
        return PhotoRow(loaded, around)
    }

    @Test
    fun `a button or a swipe turns the photos its way`() {
        val forward = PhotoTurn.between(row(1), row(2, Swipe.FORWARD))
        assertNotNull(forward)
        assertTrue(forward!!.isForward)
        assertEquals(0f, forward.progress)
        val back = PhotoTurn.between(row(2), row(1, Swipe.BACK))
        assertFalse(back!!.isForward)
    }

    @Test
    fun `without a hand, without a photo and without a change nothing turns`() {
        assertNull(PhotoTurn.between(row(1), row(2)))
        assertNull(PhotoTurn.between(PhotoRow(), row(2, Swipe.FORWARD)))
        assertNull(PhotoTurn.between(row(1), PhotoRow()))
        assertNull(PhotoTurn.between(row(2), row(2, Swipe.FORWARD)))
    }

    @Test
    fun `beside a page the neighbour comes into the middle, and no photo leaves it`() {
        // The page stands behind b, which is still below it, or already before c
        for (below in listOf(1, 2)) {
            val around = Surroundings(slides[below], previous = slides[1], next = slides[2], isCovered = true)
            val page = PhotoRow(row(below).slide, around)
            val forward = PhotoTurn.between(page, row(2))
            assertTrue(forward!!.isForward)
            assertNull(forward.old)
            assertFalse(PhotoTurn.between(page, row(1))!!.isForward)
            assertNull(PhotoTurn.between(page, row(3)))
        }
    }

    @Test
    fun `nothing turns below a page that has just come`() {
        assertNull(PhotoTurn.between(row(1), row(2, Swipe.FORWARD, isCovered = true)))
    }

    @Test
    fun `a row waits for the photo that is still loading`() {
        assertTrue(PhotoRow().isComplete)
        assertTrue(row(1).isComplete)
        assertFalse(PhotoRow(row(1).slide, row(2).around).isComplete)
    }
}

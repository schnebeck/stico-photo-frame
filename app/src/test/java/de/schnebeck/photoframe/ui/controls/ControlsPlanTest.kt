// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.domain.model.CalendarPaper
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.ui.pages.PageColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ControlsPlanTest {
    private val displays = listOf(
        1280 to 800, 800 to 1280, 1920 to 1200, 1200 to 1920, 1024 to 600, 600 to 1024, 1024 to 768, 640 to 360,
    )

    private fun plan(width: Dp, height: Dp) = ControlsPlan(width, height, PageColors.of(CalendarPaper.LIGHT))

    @Test
    fun `nothing overlaps and everything is on the display`() {
        for ((width, height) in displays) {
            val plan = plan(width.dp, height.dp)
            val bars = PageArea(0f, height - plan.barsHeight.value, width.toFloat(), plan.barsHeight.value)
            val areas = listOf(plan.photo, plan.text, plan.previous, plan.next, bars)
            areas.forEachIndexed { index, area ->
                val place = "$index on $width x $height: $area"
                assertTrue(area.width > 0 && area.height > 0, place)
                assertTrue(area.left >= 0 && area.top >= 0, place)
                assertTrue(area.right <= width + TOLERANCE && area.bottom <= height + TOLERANCE, place)
                areas.drop(index + 1).forEach { other -> assertTrue(area.isApartFrom(other), "$place and $other") }
            }
        }
    }

    @Test
    fun `the photo keeps the largest part, in the middle of the display`() {
        for ((width, height) in displays) {
            val plan = plan(width.dp, height.dp)
            assertEquals(width / 2f, plan.photo.left + plan.photo.width / 2, TOLERANCE)
            assertTrue(plan.photo.width * plan.photo.height > 2 * plan.next.width * plan.next.height)
        }
    }

    @Test
    fun `a neighbour beside the photo is clearly smaller, whatever its format`() {
        for ((width, height) in displays.filter { (width, height) -> width > height }) {
            val plan = plan(width.dp, height.dp)
            assertTrue(plan.next.height < 0.7f * plan.photo.height)
            assertTrue(plan.next.width < 0.5f * plan.photo.width)
            assertEquals(plan.photo.top + plan.photo.height / 2, plan.next.top + plan.next.height / 2, TOLERANCE)
        }
    }

    @Test
    fun `the picture of a neighbour is in its place, with room for the name below it`() {
        for ((width, height) in displays) {
            val plan = plan(width.dp, height.dp)
            for ((picture, place) in listOf(plan.previousPicture to plan.previous, plan.nextPicture to plan.next)) {
                assertTrue(picture.width > 0 && picture.height > 0, "$picture")
                assertTrue(picture.left >= place.left && picture.right <= place.right + TOLERANCE)
                val name = if (plan.style.isWide) 0f else plan.labelHeight.value
                assertTrue(picture.top >= place.top && picture.bottom + name <= place.bottom + TOLERANCE)
            }
        }
    }

    @Test
    fun `on a wide display the outer buttons stand below the neighbours`() {
        val plan = plan(1280.dp, 800.dp)
        assertEquals(plan.previous.width, plan.sideWidth.value, TOLERANCE)
        assertEquals(plan.style.padding.value, plan.previous.left, TOLERANCE)
        assertEquals(1280f - plan.style.padding.value, plan.next.right, TOLERANCE)
    }

    private val PageArea.right: Float
        get() = left + width

    private val PageArea.bottom: Float
        get() = top + height

    private fun PageArea.isApartFrom(other: PageArea): Boolean =
        right <= other.left + TOLERANCE || other.right <= left + TOLERANCE ||
            bottom <= other.top + TOLERANCE || other.bottom <= top + TOLERANCE

    private companion object {
        const val TOLERANCE = 0.05f
    }
}

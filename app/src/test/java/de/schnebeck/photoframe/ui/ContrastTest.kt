// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.schnebeck.photoframe.domain.model.CalendarPaper
import de.schnebeck.photoframe.ui.notes.SlipColors
import de.schnebeck.photoframe.ui.overlay.Ink
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.theme.FrameColors
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Texts of the running frame reach the contrast that WCAG asks for people with low vision. */
class ContrastTest {
    @Test
    fun `texts on the pages are readable`() {
        val pages = CalendarPaper.entries.map(PageColors::of) + PageColors.Station
        pages.forEachIndexed { index, colors ->
            assertReadable("text $index", colors.text, listOf(colors.ground, colors.button))
            assertReadable("muted $index", colors.muted, listOf(colors.ground, colors.button))
            assertReadable("red $index", colors.red, listOf(colors.ground))
        }
        assertReadable("way back", FrameColors.OnBrass, listOf(FrameColors.Brass))
    }

    @Test
    fun `notes are readable`() {
        assertReadable("text", SlipColors.Text, listOf(SlipColors.Paper))
        assertReadable("time", SlipColors.Muted, listOf(SlipColors.Paper))
    }

    @Test
    fun `texts on the calendar page are readable`() {
        val papers = listOf(Ink.OnLightPaper to FrameColors.CalendarPaper, Ink.OnDarkPaper to FrameColors.Panel)
        papers.forEachIndexed { index, (ink, paper) ->
            assertReadable("text $index", ink.text, listOf(paper))
            assertReadable("muted $index", ink.muted, listOf(paper))
            assertReadable("sunday $index", ink.sunday, listOf(paper, ink.holidayPlate))
        }
    }

    @Test
    fun `days below the text marker are readable`() {
        val grounds = listOf(FrameColors.Marker, FrameColors.MarkerOverlap)
        assertReadable("day", FrameColors.OnMarker, grounds)
        assertReadable("sunday", FrameColors.OnMarkerRed, grounds)
    }

    private fun assertReadable(name: String, text: Color, grounds: List<Color>) {
        grounds.forEach { ground ->
            val ratio = contrast(text, ground)
            assertTrue(ratio >= ENHANCED_CONTRAST, "$name has a contrast of only $ratio")
        }
    }

    private fun contrast(one: Color, other: Color): Float {
        val (dark, light) = listOf(one.luminance(), other.luminance()).sorted()
        return (light + FLARE) / (dark + FLARE)
    }

    private companion object {
        /** Level AAA for texts of any size. */
        const val ENHANCED_CONTRAST = 7f
        const val FLARE = 0.05f
    }
}

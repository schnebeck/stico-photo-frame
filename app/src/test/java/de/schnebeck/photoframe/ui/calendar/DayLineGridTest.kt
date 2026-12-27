// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.calendar

import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.ui.overlay.OverlayStyle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DayLineGridTest {
    @Test
    fun `a wide display shows the month in one line`() {
        val grid = DayLineGrid(1240.dp, OverlayStyle.of(1280.dp, 800.dp))
        assertEquals(31, grid.daysPerLine)
        assertTrue(grid.isSingleLine)
        assertEquals(40.dp, grid.cell)
    }

    @Test
    fun `a narrow display takes two lines with larger days`() {
        val grid = DayLineGrid(760.dp, OverlayStyle.of(800.dp, 1280.dp))
        assertEquals(16, grid.daysPerLine)
        assertFalse(grid.isSingleLine)
        assertEquals(47.5.dp, grid.cell)
    }

    @Test
    fun `days do not grow beyond the largest size`() {
        val style = OverlayStyle.of(3000.dp, 800.dp)
        assertEquals(style.maxCalendarCell, DayLineGrid(2960.dp, style).cell)
    }

    @Test
    fun `the panel has room for every line`() {
        val style = OverlayStyle.of(800.dp, 1280.dp)
        val grid = DayLineGrid(760.dp, style)
        assertTrue(grid.panelHeight > grid.cell * 2 + style.lineTitleHeight)
    }

    @Test
    fun `the strip leaves most of the display to the photo`() {
        val grid = DayLineGrid(1240.dp, OverlayStyle.of(1280.dp, 800.dp))
        assertTrue(grid.panelHeight < 800.dp * 0.18f, "${grid.panelHeight}")
    }
}

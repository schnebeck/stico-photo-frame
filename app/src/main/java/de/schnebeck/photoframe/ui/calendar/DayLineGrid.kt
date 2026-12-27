// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.calendar

import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.ui.overlay.OverlayStyle

/** Division of the day line; on narrow displays it takes several lines, so that the digits stay readable. */
class DayLineGrid(width: Dp, style: OverlayStyle) {
    private val lines = (1..LONGEST_MONTH).first { width / daysIn(it) >= style.minCalendarCell || daysIn(it) == 1 }

    val daysPerLine: Int = daysIn(lines)
    val isSingleLine: Boolean = lines == 1

    /** Edge of the square of a day. */
    val cell: Dp = minOf(width / daysPerLine, style.maxCalendarCell)

    /** Height of the row with month and time and of all days below it. */
    val panelHeight: Dp = style.lineTitleHeight + cell * (1 + WEEKDAY_SHARE) * lines + style.lineBottomSpace

    private fun daysIn(lines: Int): Int = (LONGEST_MONTH + lines - 1) / lines

    companion object {
        /** Height of the name of a day compared with its number. */
        const val WEEKDAY_SHARE = 0.75f
        private const val LONGEST_MONTH = 31
    }
}

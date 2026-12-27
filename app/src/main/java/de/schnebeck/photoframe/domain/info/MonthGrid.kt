// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.DayOfWeek
import java.time.YearMonth

/** The days of one month in rows of seven, as a wall calendar shows them. */
data class MonthGrid(
    val weekdays: List<DayOfWeek>,
    /** Day numbers of each week; null stands for a day of a neighbouring month. */
    val weeks: List<List<Int?>>,
) {
    companion object {
        private const val DAYS_PER_WEEK = 7

        fun of(month: YearMonth, firstDayOfWeek: DayOfWeek): MonthGrid {
            val leadingDays = Math.floorMod(month.atDay(1).dayOfWeek.value - firstDayOfWeek.value, DAYS_PER_WEEK)
            val cells = List<Int?>(leadingDays) { null } + (1..month.lengthOfMonth())
            return MonthGrid(
                weekdays = List(DAYS_PER_WEEK) { firstDayOfWeek.plus(it.toLong()) },
                weeks = cells.chunked(DAYS_PER_WEEK).map { week -> List(DAYS_PER_WEEK) { week.getOrNull(it) } },
            )
        }
    }
}

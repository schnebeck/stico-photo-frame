// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.DayOfWeek
import java.time.YearMonth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MonthGridTest {
    @Test
    fun `the week starts on the first day of the region`() {
        val monday = MonthGrid.of(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), monday.weeks.first())
        assertEquals(DayOfWeek.MONDAY, monday.weekdays.first())
        assertEquals(DayOfWeek.SUNDAY, monday.weekdays.last())
        val sunday = MonthGrid.of(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertEquals(listOf(null, null, 1, 2, 3, 4, 5), sunday.weeks.first())
        assertEquals(listOf(27, 28, 29, 30, 31, null, null), sunday.weeks.last())
    }

    @Test
    fun `every month has all its days in full weeks`() {
        for (offset in 0L until 60L) {
            val month = YearMonth.of(2024, 1).plusMonths(offset)
            val grid = MonthGrid.of(month, DayOfWeek.MONDAY)
            assertTrue(grid.weeks.all { it.size == 7 })
            assertEquals((1..month.lengthOfMonth()).toList(), grid.weeks.flatten().filterNotNull())
            val column = grid.weeks.first { 1 in it }.indexOf(1)
            assertEquals(month.atDay(1).dayOfWeek, grid.weekdays[column])
        }
    }

    @Test
    fun `a month can fill exactly four weeks`() {
        assertEquals(4, MonthGrid.of(YearMonth.of(2027, 2), DayOfWeek.MONDAY).weeks.size)
    }
}

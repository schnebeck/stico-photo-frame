// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CalendarLogicTest {
    private val week = 7

    @Test
    fun `a touch counts for the closest marked day`() {
        // December 2026 begins on a Tuesday: one empty place before it
        assertEquals(25, CalendarTouch.target(day = 25, today = 1, marked = setOf(25, 26), columns = week, offset = 1))
        assertEquals(25, CalendarTouch.target(day = 18, today = 1, marked = setOf(25), columns = week, offset = 1))
        assertEquals(26, CalendarTouch.target(day = 19, today = 1, marked = setOf(24, 26), columns = week, offset = 1))
        assertEquals(11, CalendarTouch.target(day = 11, today = 1, marked = setOf(25), columns = week, offset = 1))
    }

    @Test
    fun `today opens itself next to a marked day`() {
        for (columns in listOf(week, 16, 31)) {
            assertEquals(27, CalendarTouch.target(day = 27, today = 27, marked = setOf(25, 26), columns, offset = 1))
        }
        assertEquals(28, CalendarTouch.target(day = 28, today = 27, marked = setOf(25), week, offset = 1))
    }

    @Test
    fun `days at both ends of neighbouring weeks are not close`() {
        // The 6th is a Sunday at the end of its line, the 7th a Monday at the start of the next one
        assertEquals(6, CalendarTouch.target(day = 6, today = 1, marked = setOf(7), columns = week, offset = 1))
        assertEquals(7, CalendarTouch.target(day = 6, today = 1, marked = setOf(7), columns = 31, offset = 0))
    }

    private fun month(number: Int, count: Int) = AgendaMonth(
        YearMonth.of(2027, number),
        List(count) { AgendaEntry(LocalDate.of(2027, number, it + 1), "Guest $it") },
    )

    @Test
    fun `columns repeat the heading of a divided month`() {
        val columns = AgendaColumns.divide(listOf(month(1, 5)), rowsPerColumn = 4)
        assertEquals(listOf(4, 3), columns.map { it.size })
        assertTrue(columns.all { it.first() == AgendaRow.Heading(YearMonth.of(2027, 1)) })
        assertEquals(5, columns.flatten().count { it is AgendaRow.Item })
    }

    @Test
    fun `no heading stands alone at the end of a column`() {
        val columns = AgendaColumns.divide(listOf(month(1, 2), month(2, 1)), rowsPerColumn = 4)
        assertEquals(listOf(3, 2), columns.map { it.size })
        assertTrue(columns.none { it.last() is AgendaRow.Heading })
        assertTrue(AgendaColumns.divide(emptyList(), rowsPerColumn = 4).isEmpty())
    }

    private fun hours(from: LocalDateTime, count: Int, kind: WeatherKind, rainChance: Double) =
        List(count) { HourForecast(from.plusHours(it.toLong()), temperature = it.toDouble(), kind, rainChance) }

    @Test
    fun `hours become parts of the day`() {
        val noon = LocalDateTime.of(2026, 12, 27, 12, 0)
        val parts = DayParts.of(hours(noon, count = 18, WeatherKind.CLOUDY, rainChance = 10.0))
        assertEquals(listOf(DayPart.AFTERNOON, DayPart.EVENING, DayPart.NIGHT), parts.map { it.part })
        assertEquals(listOf(5.0, 11.0, 12.0), parts.map { it.temperature })
        assertEquals(LocalDate.of(2026, 12, 28), parts.last().date)
    }

    @Test
    fun `a part that is nearly over is left out`() {
        val noon = LocalDateTime.of(2026, 12, 27, 12, 0)
        val parts = DayParts.of(hours(noon, count = 12, WeatherKind.CLEAR, rainChance = 0.0))
        assertEquals(2, DayParts.from(noon.withHour(16), parts).size)
        assertEquals(listOf(DayPart.EVENING), DayParts.from(noon.withHour(17).withMinute(30), parts).map { it.part })
    }

    @Test
    fun `likely rain decides about symbol and advice`() {
        val noon = LocalDateTime.of(2026, 12, 27, 12, 0)
        val dry = hours(noon, count = 5, WeatherKind.CLOUDY, rainChance = 20.0)
        val wet = hours(noon.plusHours(5), count = 1, WeatherKind.RAIN, rainChance = 80.0)
        val part = DayParts.of(dry + wet).single()
        assertEquals(WeatherKind.RAIN, part.kind)
        assertEquals(WeatherAdvice.RAIN, WeatherAdvice.of(WeatherKind.CLOUDY, listOf(part)))
        val unlikely = DayParts.of(dry + wet.map { it.copy(rainChance = 30.0) }).single()
        assertEquals(WeatherKind.CLOUDY, unlikely.kind)
        assertEquals(WeatherAdvice.DRY, adviceAt(8.0, unlikely))
        assertEquals(WeatherAdvice.FROST, adviceAt(-2.0, unlikely))
        assertEquals(WeatherAdvice.HEAT, adviceAt(33.0, unlikely))
    }

    @Test
    fun `rain that falls now counts even if the next hours are dry`() {
        val noon = LocalDateTime.of(2026, 12, 27, 12, 0)
        val part = DayParts.of(hours(noon, count = 5, WeatherKind.CLOUDY, rainChance = 5.0)).single()
        assertEquals(WeatherAdvice.RAIN, adviceAt(8.0, part, now = WeatherKind.RAIN))
    }

    private fun adviceAt(temperature: Double, part: PartForecast, now: WeatherKind = WeatherKind.CLOUDY) =
        WeatherAdvice.of(now, listOf(part.copy(temperature = temperature)))
}

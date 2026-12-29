// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import de.schnebeck.photoframe.domain.notes.FrameNote
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpecialDaysTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val newYear = Holiday(LocalDate.of(2027, 1, 1), "New Year")
    private val christmas = Holiday(LocalDate.of(2026, 12, 25), "Christmas")
    private val birthdays = listOf(
        Birthday("Past", MonthDay.of(12, 2), 1950),
        Birthday("Today", MonthDay.of(12, 27), 1986),
        Birthday("Soon", MonthDay.of(12, 30), null),
        Birthday("New Year child", MonthDay.of(1, 1), 2000),
    )
    private val days = SpecialDays.of(today, birthdays, listOf(newYear, christmas))

    @Test
    fun `the next days start with today and join birthdays and holidays`() {
        assertEquals(
            listOf(today, LocalDate.of(2026, 12, 30), newYear.date, LocalDate.of(2027, 12, 2)),
            days.upcoming.take(4).map { it.date },
        )
        val firstOfJanuary = days.on(newYear.date)
        assertEquals(listOf("New Year"), firstOfJanuary?.holidays)
        assertEquals(listOf(BirthdayEntry("New Year child", 27)), firstOfJanuary?.birthdays)
    }

    @Test
    fun `a birthday that has passed stands in the next year only`() {
        val agenda = days.birthdayAgenda()
        val months = listOf(YearMonth.of(2026, 12), YearMonth.of(2027, 1), YearMonth.of(2027, 12))
        assertEquals(months, agenda.map { it.month })
        assertEquals(listOf("Today", "Soon"), agenda.first().entries.map { it.name })
        assertEquals(AgendaEntry(LocalDate.of(2027, 12, 2), "Past", 77), agenda.last().entries.single())
        assertEquals(birthdays.size, agenda.sumOf { it.entries.size })
    }

    @Test
    fun `the calendar still marks the days of the month that have passed`() {
        val month = YearMonth.of(2026, 12)
        assertEquals(setOf(2, 27, 30), days.birthdaysIn(month))
        assertEquals(setOf(25), days.holidaysIn(month))
        assertEquals(listOf(BirthdayEntry("Past", 76)), days.on(LocalDate.of(2026, 12, 2))?.birthdays)
    }

    @Test
    fun `neighbours lead from one special day to the next`() {
        assertEquals(christmas.date, days.before(today)?.date)
        assertEquals(LocalDate.of(2026, 12, 30), days.after(today)?.date)
        assertNull(days.before(LocalDate.of(2026, 12, 2)))
        assertNull(days.after(LocalDate.of(2027, 12, 2)))
        assertNull(days.on(LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun `single days lead as far as birthdays and holidays are known`() {
        assertEquals(LocalDate.of(2026, 12, 28), days.dateBeside(today, 1))
        assertEquals(LocalDate.of(2026, 12, 26), days.dateBeside(today, -1))
        assertEquals(LocalDate.of(2027, 1, 1), days.dateBeside(LocalDate.of(2026, 12, 31), 1))
        assertNull(days.dateBeside(LocalDate.of(2026, 12, 1), -1))
        assertNull(days.dateBeside(LocalDate.of(2027, 12, 26), 1))
    }

    private fun note(day: String) = FrameNote(day, "Anna", "Text", Instant.parse("${day}T12:00:00Z"))

    @Test
    fun `days with notes are marked and lead back to the month of the first one`() {
        val notes = listOf(note("2026-12-24"), note("2026-10-14"), note("2026-12-02"))
        val written = SpecialDays.of(today, birthdays, listOf(newYear, christmas), notes, ZoneOffset.UTC)
        assertEquals(setOf(2, 24), written.notesIn(YearMonth.of(2026, 12)))
        assertEquals(listOf("2026-10-14"), written.on(LocalDate.of(2026, 10, 14))?.notes?.map { it.key })
        assertEquals(LocalDate.of(2026, 12, 24), written.before(christmas.date)?.date)
        assertEquals(LocalDate.of(2026, 10, 14), written.before(LocalDate.of(2026, 12, 2))?.date)
        assertEquals(LocalDate.of(2026, 10, 1), written.dateBeside(LocalDate.of(2026, 10, 2), -1))
        assertNull(written.dateBeside(LocalDate.of(2026, 10, 1), -1))
    }

    @Test
    fun `a note alone is no event to look forward to`() {
        val quiet = SpecialDays.of(today, emptyList(), emptyList(), listOf(note("2026-12-27")), ZoneOffset.UTC)
        assertTrue(quiet.upcoming.isEmpty())
        assertEquals(1, quiet.on(today)?.notes?.size)
    }

    @Test
    fun `leap day birthdays are celebrated in every year`() {
        val leap = listOf(Birthday("Leap", MonthDay.of(2, 29), 2000))
        val common = SpecialDays.of(LocalDate.of(2027, 2, 1), leap, emptyList())
        assertEquals(setOf(28), common.birthdaysIn(YearMonth.of(2027, 2)))
        val leapYear = SpecialDays.of(LocalDate.of(2028, 2, 1), leap, emptyList())
        assertEquals(setOf(29), leapYear.birthdaysIn(YearMonth.of(2028, 2)))
    }

    @Test
    fun `without sources there is nothing special`() {
        val none = SpecialDays.of(today, emptyList(), emptyList())
        assertTrue(none.upcoming.isEmpty())
        assertTrue(none.birthdayAgenda().isEmpty())
        assertTrue(none.holidayAgenda().isEmpty())
    }
}

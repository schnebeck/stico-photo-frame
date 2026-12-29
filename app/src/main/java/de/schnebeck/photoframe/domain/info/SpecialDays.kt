// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import de.schnebeck.photoframe.domain.notes.FrameNote
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Public holiday at the place of the frame. */
data class Holiday(
    val date: LocalDate,
    val name: String,
)

data class BirthdayEntry(
    val name: String,
    /** Age reached on that day, if the year of birth is known. */
    val age: Int?,
)

/** Day with at least one holiday, birthday or note. */
data class SpecialDay(
    val date: LocalDate,
    val holidays: List<String>,
    val birthdays: List<BirthdayEntry>,
    /** Notes that arrived on this day, the oldest first. */
    val notes: List<FrameNote> = emptyList(),
) {
    /** Whether the day has more to tell than its notes. */
    val isFestive: Boolean
        get() = holidays.isNotEmpty() || birthdays.isNotEmpty()
}

/** Line of a list of birthdays or holidays. */
data class AgendaEntry(
    val date: LocalDate,
    val name: String,
    val age: Int? = null,
)

data class AgendaMonth(
    val month: YearMonth,
    val entries: List<AgendaEntry>,
)

/**
 * Holidays, birthdays and days with notes in the order of their dates: all of the current month, because
 * the calendar marks them, everything up to one year ahead, and back to the month of the first note.
 */
class SpecialDays private constructor(
    private val today: LocalDate,
    private val known: ClosedRange<LocalDate>,
    private val days: List<SpecialDay>,
) {
    /** Holidays and birthdays of today and of the days to come. */
    val upcoming: List<SpecialDay> = days.filter { it.date >= today && it.isFestive }

    fun on(date: LocalDate): SpecialDay? = days.firstOrNull { it.date == date }

    fun before(date: LocalDate): SpecialDay? = days.lastOrNull { it.date < date }

    fun after(date: LocalDate): SpecialDay? = days.firstOrNull { it.date > date }

    /** The date [step] days away, or null where birthdays and holidays are unknown. */
    fun dateBeside(date: LocalDate, step: Int): LocalDate? = date.plusDays(step.toLong()).takeIf { it in known }

    fun holidaysIn(month: YearMonth): Set<Int> = daysIn(month) { it.holidays.isNotEmpty() }

    fun birthdaysIn(month: YearMonth): Set<Int> = daysIn(month) { it.birthdays.isNotEmpty() }

    fun notesIn(month: YearMonth): Set<Int> = daysIn(month) { it.notes.isNotEmpty() }

    /** Each birthday once; one that has passed this year stands in the next year. */
    fun birthdayAgenda(): List<AgendaMonth> = agenda { day ->
        day.birthdays.map { AgendaEntry(day.date, it.name, it.age) }
    }

    fun holidayAgenda(): List<AgendaMonth> = agenda { day -> day.holidays.map { AgendaEntry(day.date, it) } }

    private fun agenda(entriesOf: (SpecialDay) -> List<AgendaEntry>): List<AgendaMonth> = upcoming
        .flatMap(entriesOf)
        .groupBy { YearMonth.from(it.date) }
        .map { (month, entries) -> AgendaMonth(month, entries) }

    private fun daysIn(month: YearMonth, isWanted: (SpecialDay) -> Boolean): Set<Int> = days
        .filter { YearMonth.from(it.date) == month && isWanted(it) }
        .map { it.date.dayOfMonth }
        .toSet()

    companion object {
        fun of(
            today: LocalDate,
            birthdays: List<Birthday>,
            holidays: List<Holiday>,
            notes: List<FrameNote> = emptyList(),
            zone: ZoneId = ZoneId.systemDefault(),
        ): SpecialDays {
            val written = notes.sortedBy { it.receivedAt }.groupBy { it.dayIn(zone) }
            val start = minOf(today, written.keys.minOrNull() ?: today).withDayOfMonth(1)
            val end = today.plusYears(1).minusDays(1)
            val celebrated = birthdays
                .flatMap { birthday -> (start.year..end.year).map { birthday.dateIn(it) to birthday } }
                .filter { (date, _) -> date in start..end }
                .groupBy({ it.first }, { (date, birthday) -> BirthdayEntry(birthday.name, birthday.ageIn(date.year)) })
            val free = holidays.filter { it.date in start..end }.groupBy({ it.date }, { it.name })
            val days = (celebrated.keys + free.keys + written.keys).sorted().map { date ->
                val born = celebrated[date].orEmpty().sortedBy { it.name }
                SpecialDay(date, free[date].orEmpty(), born, written[date].orEmpty())
            }
            return SpecialDays(today, start..end, days)
        }
    }
}

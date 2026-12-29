// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.LocalDate
import java.time.YearMonth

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

/** Day with at least one holiday or birthday. */
data class SpecialDay(
    val date: LocalDate,
    val holidays: List<String>,
    val birthdays: List<BirthdayEntry>,
)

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
 * Holidays and birthdays in the order of their dates: all of the current month, because the calendar
 * marks them, and everything up to one year ahead.
 */
class SpecialDays private constructor(
    private val today: LocalDate,
    private val known: ClosedRange<LocalDate>,
    private val days: List<SpecialDay>,
) {
    /** Today, if it is special, and the days to come. */
    val upcoming: List<SpecialDay> = days.filter { it.date >= today }

    fun on(date: LocalDate): SpecialDay? = days.firstOrNull { it.date == date }

    fun before(date: LocalDate): SpecialDay? = days.lastOrNull { it.date < date }

    fun after(date: LocalDate): SpecialDay? = days.firstOrNull { it.date > date }

    /** The date [step] days away, or null where birthdays and holidays are unknown. */
    fun dateBeside(date: LocalDate, step: Int): LocalDate? = date.plusDays(step.toLong()).takeIf { it in known }

    fun holidaysIn(month: YearMonth): Set<Int> = daysIn(month) { it.holidays.isNotEmpty() }

    fun birthdaysIn(month: YearMonth): Set<Int> = daysIn(month) { it.birthdays.isNotEmpty() }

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
        fun of(today: LocalDate, birthdays: List<Birthday>, holidays: List<Holiday>): SpecialDays {
            val start = today.withDayOfMonth(1)
            val end = today.plusYears(1).minusDays(1)
            val celebrated = birthdays
                .flatMap { birthday -> (start.year..end.year).map { birthday.dateIn(it) to birthday } }
                .filter { (date, _) -> date in start..end }
                .groupBy({ it.first }, { (date, birthday) -> BirthdayEntry(birthday.name, birthday.ageIn(date.year)) })
            val free = holidays.filter { it.date in start..end }.groupBy({ it.date }, { it.name })
            val days = (celebrated.keys + free.keys).sorted().map { date ->
                SpecialDay(date, free[date].orEmpty(), celebrated[date].orEmpty().sortedBy { it.name })
            }
            return SpecialDays(today, start..end, days)
        }
    }
}

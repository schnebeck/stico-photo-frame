// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.info.BirthdayEntry
import de.schnebeck.photoframe.domain.info.SpecialDay
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.domain.notes.FrameNote
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun rememberSpecialDays(info: FrameInfo, notes: List<FrameNote>, today: LocalDate): SpecialDays =
    remember(info.birthdays, info.holidays, notes, today) {
        SpecialDays.of(today, info.birthdays, info.holidays, notes)
    }

/** Distance of [date] in words: today, tomorrow, in five days, three days ago. */
@Composable
fun relativeDay(today: LocalDate, date: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date).toInt()
    return when {
        days == 0 -> stringResource(R.string.day_today)
        days == 1 -> stringResource(R.string.day_tomorrow)
        days == -1 -> stringResource(R.string.day_yesterday)
        days > 0 -> pluralStringResource(R.plurals.day_in_days, days, days)
        else -> pluralStringResource(R.plurals.day_days_ago, -days, -days)
    }
}

/** Number of the week by the rules of the region, which also decide on which day a week begins. */
fun weekNumber(date: LocalDate, locale: Locale): Int = date.get(WeekFields.of(locale).weekOfWeekBasedYear())

/** Day and time of [moment]; the last two days have names. */
@Composable
fun momentText(moment: Instant, now: LocalDateTime): String {
    val local = LocalDateTime.ofInstant(moment, ZoneId.systemDefault())
    val today = now.toLocalDate()
    val date = local.toLocalDate()
    val day = if (date == today || date == today.minusDays(1)) {
        relativeDay(today, date)
    } else {
        rememberClockFormats().day.format(local)
    }
    return stringResource(R.string.text_pair, day, timeText(local))
}

/** One sentence for each holiday and each birthday of [day]. */
@Composable
fun eventTexts(day: SpecialDay, today: LocalDate): List<String> =
    day.holidays + day.birthdays.map { birthdayText(it, isPast = day.date < today) }

@Composable
private fun birthdayText(entry: BirthdayEntry, isPast: Boolean): String {
    val age = entry.age
    return when {
        age == null && isPast -> stringResource(R.string.birthday_was, entry.name)
        age == null -> stringResource(R.string.birthday_is, entry.name)
        isPast -> stringResource(R.string.birthday_turned, entry.name, age)
        else -> stringResource(R.string.birthday_turns, entry.name, age)
    }
}

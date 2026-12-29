// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.SpecialDay
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.ui.common.eventTexts
import de.schnebeck.photoframe.ui.common.relativeDay
import de.schnebeck.photoframe.ui.notes.NoteStack
import java.time.LocalDate
import java.time.LocalDateTime

/** The notes keep at least this part of the height, however many birthdays there are. */
private const val EVENT_SHARE = 0.4f

/** Everything that makes [date] special: holidays, birthdays, and below them the notes of the day. */
@Composable
fun DayEvents(
    date: LocalDate,
    days: SpecialDays,
    now: LocalDateTime,
    style: PageStyle,
    zone: SwipeZone,
    modifier: Modifier,
) {
    val day = days.on(date)
    if (day == null || day.notes.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.CenterStart) { Events(date, day, days, now, style, Modifier) }
        return
    }
    BoxWithConstraints(modifier) {
        val eventHeight = maxHeight * EVENT_SHARE
        Column(verticalArrangement = Arrangement.spacedBy(style.gap)) {
            if (day.isFestive) {
                Events(date, day, days, now, style, Modifier.heightIn(max = eventHeight))
            }
            NoteStack(day.notes, now, style, zone, Modifier.fillMaxWidth().weight(1f))
        }
    }
}

@Composable
private fun Events(
    date: LocalDate,
    day: SpecialDay?,
    days: SpecialDays,
    now: LocalDateTime,
    style: PageStyle,
    modifier: Modifier,
) {
    val today = now.toLocalDate()
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(style.gap),
    ) {
        if (day == null) {
            Text(stringResource(R.string.day_nothing), style = style.title)
            val next = days.upcoming.firstOrNull { it.date > date }
            next?.let { NextDay(it, today, style) }
        } else {
            EventList(day, today, style)
        }
    }
}

@Composable
private fun EventList(day: SpecialDay, today: LocalDate, style: PageStyle) {
    val texts = eventTexts(day, today)
    texts.forEachIndexed { index, text ->
        val isHoliday = index < day.holidays.size
        val color = if (isHoliday) style.colors.red else style.colors.text
        Row(horizontalArrangement = Arrangement.spacedBy(style.gap), verticalAlignment = Alignment.CenterVertically) {
            val icon = if (isHoliday) CoreR.drawable.ic_calendar else R.drawable.ic_cake
            Icon(painterResource(icon), null, Modifier.size(style.icon), color)
            Text(text, style = style.event(texts.size).copy(color = color))
        }
    }
}

@Composable
private fun NextDay(day: SpecialDay, today: LocalDate, style: PageStyle) {
    val text = eventTexts(day, today).first()
    Text(stringResource(R.string.day_next, text, relativeDay(today, day.date)), style = style.body)
}

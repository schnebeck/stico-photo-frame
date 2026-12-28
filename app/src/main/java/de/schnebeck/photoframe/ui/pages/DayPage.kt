// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.SpecialDay
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.ui.common.eventTexts
import de.schnebeck.photoframe.ui.common.relativeDay
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.weekNumber
import java.time.DayOfWeek
import java.time.LocalDate

/** Share of the leaf in the width beside the events, and in the height above them. */
private const val LEAF_WEIGHT = 0.7f
private const val TALL_LEAF_WEIGHT = 1.6f
private val LeafPaper = Color(0xFFFFFDF8)
private val LeafInk = Color(0xFF2B2622)
private val LeafRed = Color(0xFF861610)

/** One day as the leaf of a tear-off calendar, beside it everything that makes the day special. */
@Composable
fun DayPage(
    date: LocalDate,
    days: SpecialDays,
    today: LocalDate,
    colors: PageColors,
    onDay: (LocalDate) -> Unit,
    onClose: () -> Unit,
) {
    var shown by remember(date) { mutableStateOf(date) }
    PageLayout(
        colors = colors,
        onClose = onClose,
        buttons = { style ->
            NeighbourButton(R.string.day_before, days.before(shown), style, onDay)
            NeighbourButton(R.string.day_after, days.after(shown), style, onDay)
        },
        onSwipe = { swipe ->
            val next = if (swipe.isForward) days.after(shown) else days.before(shown)
            next?.also { shown = it.date } != null
        },
    ) { style ->
        val day = days.on(shown)
        if (style.isWide) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(style.padding * 2)) {
                Leaf(shown, day, today, style, Modifier.weight(LEAF_WEIGHT).fillMaxHeight())
                Events(shown, day, days, today, style, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.padding)) {
                Leaf(shown, day, today, style, Modifier.weight(TALL_LEAF_WEIGHT).fillMaxWidth())
                Events(shown, day, days, today, style, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

/** Without a neighbour its place stays free, so that the other button does not move below the finger. */
@Composable
private fun RowScope.NeighbourButton(label: Int, day: SpecialDay?, style: PageStyle, onDay: (LocalDate) -> Unit) {
    if (day == null) {
        Spacer(Modifier.weight(1f))
        return
    }
    BigButton(
        text = stringResource(label),
        style = style,
        onClick = { onDay(day.date) },
        modifier = Modifier.weight(1f),
        hint = rememberClockFormats().dayAndMonth.format(day.date),
    )
}

@Composable
private fun Leaf(date: LocalDate, day: SpecialDay?, today: LocalDate, style: PageStyle, modifier: Modifier) {
    val formats = rememberClockFormats()
    val week = weekNumber(date, LocalConfiguration.current.locales[0])
    val isRed = day?.holidays?.isNotEmpty() == true || date.dayOfWeek == DayOfWeek.SUNDAY
    val ink = if (isRed) LeafRed else LeafInk
    Column(
        modifier.clip(style.leafShape).background(LeafPaper),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = formats.month.format(date),
            modifier = Modifier.fillMaxWidth().background(LeafRed).padding(style.gap),
            style = style.title.copy(color = LeafPaper, textAlign = TextAlign.Center),
            maxLines = 1,
        )
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(date.dayOfMonth.toString(), style = style.leafDay.copy(color = ink), maxLines = 1)
            Text(formats.weekday.format(date), style = style.title.copy(color = ink), maxLines = 1)
            Text(relativeDay(today, date), style = style.body.copy(color = LeafInk), maxLines = 1)
        }
        Text(
            text = stringResource(R.string.day_week, week),
            modifier = Modifier.padding(bottom = style.gap),
            style = style.tileHint.copy(color = LeafInk),
            maxLines = 1,
        )
    }
}

@Composable
private fun Events(
    date: LocalDate,
    day: SpecialDay?,
    days: SpecialDays,
    today: LocalDate,
    style: PageStyle,
    modifier: Modifier,
) {
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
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

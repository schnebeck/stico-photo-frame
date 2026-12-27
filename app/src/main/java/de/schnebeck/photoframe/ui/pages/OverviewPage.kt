// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.DayParts
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.domain.info.WeatherAdvice
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.ui.common.eventTexts
import de.schnebeck.photoframe.ui.common.relativeDay
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.timeText
import de.schnebeck.photoframe.ui.overlay.degrees
import de.schnebeck.photoframe.ui.overlay.weatherIcon
import de.schnebeck.photoframe.ui.overlay.weatherName
import java.time.LocalDate
import java.time.LocalDateTime

/** Events on the overview; the list of all of them is one tap away. */
private const val SHOWN_EVENTS = 4

/** What the overview tells. */
class OverviewContent(
    val now: LocalDateTime,
    /** Null without a recent report. */
    val weather: WeatherReport?,
    val hasPlace: Boolean,
    val days: SpecialDays,
    val hasPhotos: Boolean,
    val hasQuote: Boolean,
)

/** Time, weather and the next events on one page. Each tile opens the page with everything about it. */
@Composable
fun OverviewPage(content: OverviewContent, colors: PageColors, actions: FrameActions) {
    PageLayout(
        colors = colors,
        onClose = actions::close,
        buttons = { style ->
            val modifier = Modifier.weight(1f)
            if (content.hasPhotos) {
                val open = { actions.open(FramePage.Photos) }
                BigButton(stringResource(R.string.overview_photos), style, open, modifier, CoreR.drawable.ic_pictures)
            }
            if (content.hasQuote) {
                val open = { actions.open(FramePage.Quote) }
                BigButton(stringResource(CoreR.string.quotes_title), style, open, modifier, CoreR.drawable.ic_quote)
            }
            BigButton(stringResource(R.string.menu_more), style, { actions.open(FramePage.More) }, modifier)
        },
    ) { style ->
        val today = content.now.toLocalDate()
        val clock = @Composable { modifier: Modifier ->
            ClockTile(content.now, style, modifier.tile(style) { actions.open(FramePage.Day(today)) })
        }
        val weather = @Composable { modifier: Modifier ->
            WeatherTile(content, style, modifier.tile(style) { actions.open(FramePage.Weather) })
        }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap)) {
            val line = Modifier.fillMaxWidth().weight(1f)
            if (style.isWide) {
                Row(line, horizontalArrangement = Arrangement.spacedBy(style.gap)) {
                    clock(Modifier.weight(1f))
                    weather(Modifier.weight(1f))
                }
            } else {
                clock(line)
                weather(line)
            }
            EventTile(content.days, today, style, line.tile(style) { actions.open(FramePage.Agenda) })
        }
    }
}

@Composable
private fun ClockTile(now: LocalDateTime, style: PageStyle, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().padding(style.tilePadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(timeText(now), style = style.clock, maxLines = 1)
        Text(rememberClockFormats().fullDate.format(now), style = style.body, maxLines = 1)
    }
}

@Composable
private fun WeatherTile(content: OverviewContent, style: PageStyle, modifier: Modifier) {
    val report = content.weather
    Row(
        modifier.fillMaxSize().padding(style.tilePadding),
        horizontalArrangement = Arrangement.spacedBy(style.gap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = report?.let { weatherIcon(it.kind, it.isDay) } ?: CoreR.drawable.ic_weather_partly_cloudy
        Icon(painterResource(icon), null, Modifier.size(style.largeIcon), style.colors.text)
        Column {
            if (report == null) {
                val hint = if (content.hasPlace) R.string.menu_no_weather else R.string.menu_no_place
                ButtonText(stringResource(CoreR.string.overlay_weather), style.tile)
                ButtonText(stringResource(hint), style.tileHint)
            } else {
                val parts = DayParts.from(content.now, report.parts).take(SHOWN_PARTS)
                Text(degrees(report.temperature), style = style.sky, maxLines = 1)
                ButtonText(stringResource(weatherName(report.kind)), style.tile)
                if (parts.isNotEmpty()) {
                    val advice = WeatherAdvice.of(report.kind, parts)
                    ButtonText(stringResource(advice.textId()), style.tileHint)
                }
            }
        }
    }
}

@Composable
private fun EventTile(days: SpecialDays, today: LocalDate, style: PageStyle, modifier: Modifier) {
    val lines = days.upcoming.take(SHOWN_EVENTS)
        .flatMap { day -> eventTexts(day, today).mapIndexed { index, text -> Triple(day, text, index) } }
        .take(SHOWN_EVENTS)
    Column(
        modifier.fillMaxSize().padding(horizontal = style.padding, vertical = style.gap),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(stringResource(R.string.overview_events), style = style.tile, maxLines = 1)
        if (lines.isEmpty()) {
            Text(stringResource(R.string.menu_no_events), style = style.body)
        }
        lines.forEach { (day, text, index) ->
            val isHoliday = index < day.holidays.size
            EventLine(text, relativeDay(today, day.date), isHoliday, isToday = day.date == today, style)
        }
    }
}

@Composable
private fun EventLine(text: String, distance: String, isHoliday: Boolean, isToday: Boolean, style: PageStyle) {
    val color = if (isHoliday) style.colors.red else style.colors.text
    val weight = if (isToday) FontWeight.Bold else FontWeight.Medium
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(style.gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = if (isHoliday) CoreR.drawable.ic_calendar else R.drawable.ic_cake
        Icon(painterResource(icon), null, Modifier.size(style.smallIcon), color)
        val textStyle = style.body.copy(color = color, fontWeight = weight)
        Text(text, Modifier.weight(1f), style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(distance, style = style.body.copy(fontWeight = weight), maxLines = 1)
    }
}

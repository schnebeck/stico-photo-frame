// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.info.SpecialDay
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.model.OverlaySettings
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.ui.overlay.CalendarMarks
import de.schnebeck.photoframe.ui.overlay.ClockOverlay
import de.schnebeck.photoframe.ui.overlay.EventOverlay
import de.schnebeck.photoframe.ui.overlay.MonthCalendar
import de.schnebeck.photoframe.ui.overlay.OverlayStyle
import de.schnebeck.photoframe.ui.overlay.WeatherOverlay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

private const val DAYS_PER_WEEK = 7

/** Title, names of the days and six weeks; the title is higher than a line of days. */
private const val CALENDAR_LINES = 8.6f

/** Everything the panel of a calendar page shows. */
class PanelContent(
    private val settings: OverlaySettings,
    info: FrameInfo,
    days: SpecialDays,
    place: RoundPlace?,
    val now: LocalDateTime,
    val style: OverlayStyle,
) {
    val today: LocalDate = now.toLocalDate()

    /** Null without a recent report. */
    val weather: WeatherReport? = info.weather?.takeIf { shows(OverlayKind.WEATHER) && it.isCurrent(Instant.now()) }
    val event: SpecialDay? = days.upcoming.firstOrNull()?.takeIf { shows(OverlayKind.BIRTHDAYS) }
    val marks = CalendarMarks.of(days, YearMonth.from(today), shows(OverlayKind.BIRTHDAYS))

    val place: RoundPlace? = place.takeIf { shows(OverlayKind.COUNTER) }

    fun shows(kind: OverlayKind): Boolean = settings.placement(kind).enabled
}

/** Parts of the panel that have something to show, each as a function that draws it. */
typealias PanelField = @Composable (Modifier) -> Unit

fun PanelContent.clockField(): PanelField? =
    if (shows(OverlayKind.CLOCK)) ({ ClockOverlay(now, style, it) }) else null

fun PanelContent.weatherField(): PanelField? = weather?.let { report -> { WeatherOverlay(report, style, it) } }

fun PanelContent.eventField(): PanelField? = event?.let { day -> { EventOverlay(day, today, style, it) } }

/** The given parts below each other. */
@Composable
fun PanelStack(content: PanelContent, fields: List<PanelField>) {
    Column(verticalArrangement = Arrangement.spacedBy(content.style.spacing)) {
        fields.forEach { it(Modifier) }
    }
}

/** Fields of the same width with a thin rule between them. */
@Composable
fun FieldRow(content: PanelContent, fields: List<PanelField>) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(content.style.spacing * 2),
    ) {
        fields.forEachIndexed { index, field ->
            if (index > 0) {
                VerticalDivider(color = content.style.ink.rule)
            }
            field(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** The month in the largest size that fits into the given space. */
@Composable
fun PanelMonth(content: PanelContent, width: Dp, height: Dp) {
    if (content.shows(OverlayKind.CALENDAR)) {
        val cell = minOf(width / DAYS_PER_WEEK, height / CALENDAR_LINES, content.style.maxCalendarCell)
        MonthCalendar(content.today, content.marks, content.style, cell)
    }
}

/** The month over the whole [width] like on a wall calendar, as high as the given space allows. */
@Composable
fun PanelWideMonth(content: PanelContent, width: Dp, height: Dp) {
    if (content.shows(OverlayKind.CALENDAR)) {
        val cellWidth = width / DAYS_PER_WEEK
        val cell = minOf(cellWidth, height / CALENDAR_LINES, content.style.maxCalendarCell)
        MonthCalendar(content.today, content.marks, content.style, cell, cellWidth)
    }
}

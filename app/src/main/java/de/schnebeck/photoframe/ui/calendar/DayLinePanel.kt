// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.ui.common.LocalFrameTouch
import de.schnebeck.photoframe.ui.common.columnName
import de.schnebeck.photoframe.ui.common.opens
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.timeText
import de.schnebeck.photoframe.ui.overlay.CalendarCell
import de.schnebeck.photoframe.ui.overlay.DayCell
import de.schnebeck.photoframe.ui.overlay.OverlayText
import de.schnebeck.photoframe.ui.overlay.dayTouch
import java.time.DayOfWeek
import java.time.YearMonth

/** Strip below the photo: a row with month, weekday and time, and below it all days of the month. */
@Composable
fun DayLinePanel(content: PanelContent, grid: DayLineGrid) {
    Column(Modifier.fillMaxSize()) {
        TitleRow(content, grid)
        if (content.shows(OverlayKind.CALENDAR)) {
            DayLine(content, grid)
        }
    }
}

/** The month stands in the middle; on a narrow display it moves to the left and makes room for the time. */
@Composable
private fun TitleRow(content: PanelContent, grid: DayLineGrid) {
    val touch = LocalFrameTouch.current
    val style = content.style
    val formats = rememberClockFormats()
    Box(
        Modifier
            .fillMaxWidth()
            .height(style.lineTitleHeight)
            .opens(stringResource(R.string.touch_overview), touch::showOverview),
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.fillMaxWidth()) {
            if (grid.isSingleLine) {
                Spacer(Modifier.weight(1f))
            }
            OverlayText(formats.month.format(content.today), style.lineTitle, Modifier.alignByBaseline())
            Box(Modifier.weight(1f).alignByBaseline(), contentAlignment = Alignment.CenterEnd) {
                if (content.shows(OverlayKind.CLOCK)) {
                    val weekday = formats.weekday.format(content.today)
                    OverlayText(stringResource(R.string.text_pair, weekday, timeText(content.now)), style.lineTime)
                }
            }
        }
    }
}

@Composable
private fun DayLine(content: PanelContent, grid: DayLineGrid) {
    val month = YearMonth.from(content.today)
    val title = rememberClockFormats().month.format(content.today)
    val onDay = dayTouch(content.today, content.marks, grid.daysPerLine, offset = 0)
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = title }) {
        (1..month.lengthOfMonth()).chunked(grid.daysPerLine).forEach { days ->
            // Equal shares keep the last day on the display whatever the rounding of the cells
            Row(Modifier.fillMaxWidth()) {
                days.forEach { day ->
                    Box(Modifier.weight(1f).clickable { onDay(day) }, contentAlignment = Alignment.Center) {
                        DayColumn(content, month, day, grid.cell)
                    }
                }
                // The days of a short last line stand below those of the first line
                repeat(grid.daysPerLine - days.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayColumn(content: PanelContent, month: YearMonth, day: Int, cell: Dp) {
    val style = content.style
    val date = month.atDay(day)
    val locale = LocalConfiguration.current.locales[0]
    val nameHeight = cell * DayLineGrid.WEEKDAY_SHARE
    val nameColor = if (date.dayOfWeek == DayOfWeek.SUNDAY) style.ink.sunday else style.ink.muted
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val name = style.calendarText(nameHeight).copy(color = nameColor)
        CalendarCell(columnName(date.dayOfWeek, locale), name, cell, height = nameHeight)
        DayCell(date, date == content.today, content.marks, style, cell)
    }
}

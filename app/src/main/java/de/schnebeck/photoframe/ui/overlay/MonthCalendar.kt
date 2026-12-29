// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.domain.info.CalendarTouch
import de.schnebeck.photoframe.domain.info.MonthGrid
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.ui.common.LocalFrameTouch
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.rememberTextLocale
import de.schnebeck.photoframe.ui.common.columnName
import de.schnebeck.photoframe.ui.theme.FrameColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields

private const val MARK_MARGIN_DIVISOR = 14
private const val PLATE_CORNER_PERCENT = 22

/** Days of one month that stand out in the calendar. */
@Immutable
class CalendarMarks(
    private val birthdays: Set<Int>,
    private val holidays: Set<Int>,
    private val notes: Set<Int>,
) {
    val all: Set<Int> = birthdays + holidays + notes

    fun isBirthday(day: Int): Boolean = day in birthdays

    fun isHoliday(day: Int): Boolean = day in holidays

    fun hasNote(day: Int): Boolean = day in notes

    companion object {
        fun of(days: SpecialDays, month: YearMonth, withBirthdays: Boolean) = CalendarMarks(
            birthdays = if (withBirthdays) days.birthdaysIn(month) else emptySet(),
            holidays = days.holidaysIn(month),
            notes = days.notesIn(month),
        )
    }
}

/**
 * Month of [today]: today in a red frame, birthdays marked by hand, holidays on a red plate, Sundays
 * in red, and a small note at the corner of the days that had one.
 * The marks have the size [cell]; a day takes up and can be touched over the whole [cellWidth].
 */
@Composable
fun MonthCalendar(today: LocalDate, marks: CalendarMarks, style: OverlayStyle, cell: Dp, cellWidth: Dp = cell) {
    val locale = rememberTextLocale()
    val region = LocalConfiguration.current.locales[0]
    val month = YearMonth.from(today)
    val grid = remember(month, region) { MonthGrid.of(month, WeekFields.of(region).firstDayOfWeek) }
    val onDay = dayTouch(today, marks, grid.weekdays.size, grid.weeks.first().indexOfFirst { it != null })
    val title = rememberClockFormats().month.format(today)
    val text = style.calendarText(cell)
    Column(
        Modifier.clearAndSetSemantics { contentDescription = title },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OverlayText(title, style.calendarTitle(cell), Modifier.padding(bottom = style.smallSpacing))
        Row {
            grid.weekdays.forEach { day ->
                val color = if (day == DayOfWeek.SUNDAY) style.ink.sunday else style.ink.muted
                CalendarCell(columnName(day, locale), text.copy(color = color), cellWidth, height = cell)
            }
        }
        grid.weeks.forEach { week ->
            Row {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.size(cellWidth, cell))
                    } else {
                        Box(
                            Modifier.size(cellWidth, cell).clickable { onDay(day) },
                            contentAlignment = Alignment.Center,
                        ) {
                            DayCell(month.atDay(day), day == today.dayOfMonth, marks, style, cell)
                        }
                    }
                }
            }
        }
    }
}

/** Opens the day of the month of [today] a finger most likely meant. */
@Composable
fun dayTouch(today: LocalDate, marks: CalendarMarks, columns: Int, offset: Int): (Int) -> Unit {
    val touch = LocalFrameTouch.current
    return { day ->
        val target = CalendarTouch.target(day, today.dayOfMonth, marks.all, columns, offset)
        touch.showDay(today.withDayOfMonth(target))
    }
}

/** Number of one day with its marks. */
@Composable
fun DayCell(date: LocalDate, isToday: Boolean, marks: CalendarMarks, style: OverlayStyle, cell: Dp) {
    val day = date.dayOfMonth
    val isHoliday = marks.isHoliday(day)
    val isBirthday = marks.isBirthday(day)
    val isRed = isHoliday || date.dayOfWeek == DayOfWeek.SUNDAY
    val base = style.calendarText(cell)
    val text = base.copy(
        color = when {
            isBirthday -> if (isRed) FrameColors.OnMarkerRed else FrameColors.OnMarker
            isRed -> style.ink.sunday
            else -> style.ink.text
        },
        fontWeight = if (isToday || isHoliday || isBirthday) FontWeight.Bold else base.fontWeight,
        shadow = if (isBirthday) null else base.shadow,
    )
    val ground = when {
        isHoliday -> style.ink.holidayPlate
        isToday -> style.ink.todayPlate
        else -> Color.Transparent
    }
    val plate = Modifier.background(ground, RoundedCornerShape(PLATE_CORNER_PERCENT))
    val marker = if (isBirthday) Modifier.textMarker(date.hashCode()) else Modifier
    val frame = if (isToday) Modifier.todayFrame(style.ink.today, rememberGlow()) else Modifier
    val slip = if (marks.hasNote(day)) Modifier.noteCorner() else Modifier
    val area = Modifier.padding(cell / MARK_MARGIN_DIVISOR).then(plate).then(marker).then(frame).then(slip)
    CalendarCell(day.toString(), text, cell, area)
}

@Composable
fun CalendarCell(text: String, textStyle: TextStyle, width: Dp, modifier: Modifier = Modifier, height: Dp = width) {
    Box(Modifier.size(width, height).then(modifier), contentAlignment = Alignment.Center) {
        OverlayText(text, textStyle)
    }
}

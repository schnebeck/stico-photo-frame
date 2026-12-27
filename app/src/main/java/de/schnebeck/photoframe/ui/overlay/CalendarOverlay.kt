// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.runtime.Composable
import java.time.LocalDate

/** Compact calendar of the current month on the photo. */
@Composable
fun CalendarOverlay(today: LocalDate, marks: CalendarMarks, style: OverlayStyle) {
    OverlayPlate(style) { MonthCalendar(today, marks, style, style.calendarCell) }
}

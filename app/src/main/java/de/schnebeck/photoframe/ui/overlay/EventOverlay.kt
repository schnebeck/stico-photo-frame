// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.SpecialDay
import de.schnebeck.photoframe.ui.common.LocalFrameTouch
import de.schnebeck.photoframe.ui.common.eventTexts
import de.schnebeck.photoframe.ui.common.opens
import de.schnebeck.photoframe.ui.common.relativeDay
import de.schnebeck.photoframe.ui.theme.FrameColors
import java.time.LocalDate

/** Lines for events; the page of the day shows all of them. */
private const val MAX_LINES = 2

/** The next holiday or birthday; one of today stands on a plate in the accent colour. */
@Composable
fun EventOverlay(day: SpecialDay, today: LocalDate, style: OverlayStyle, modifier: Modifier = Modifier) {
    val touch = LocalFrameTouch.current
    val area = modifier.opens(stringResource(R.string.touch_day)) { touch.showDay(day.date) }
    Box(area, contentAlignment = Alignment.CenterStart) {
        if (day.date == today) {
            Box(
                Modifier
                    .background(FrameColors.Brass, style.plateShape)
                    .padding(horizontal = style.spacing, vertical = style.smallSpacing),
            ) {
                EventLines(day, today, style.onBrass())
            }
        } else {
            OverlayPlate(style) { EventLines(day, today, style) }
        }
    }
}

@Composable
private fun EventLines(day: SpecialDay, today: LocalDate, style: OverlayStyle) {
    val texts = eventTexts(day, today)
    val shown = if (texts.size > MAX_LINES) 1 else texts.size
    val hidden = texts.size - shown
    Column(verticalArrangement = Arrangement.spacedBy(style.smallSpacing / 2)) {
        val linesPerText = MAX_LINES / texts.size.coerceAtMost(MAX_LINES)
        texts.take(shown).forEach { OverlayText(it, style.event, maxLines = linesPerText) }
        if (hidden > 0) {
            OverlayText(pluralStringResource(R.plurals.day_more_events, hidden, hidden), style.secondary)
        }
        OverlayText(relativeDay(today, day.date), style.secondary)
    }
}

/** Translucent ground that keeps longer texts readable on bright photos; paper needs none. */
@Composable
fun OverlayPlate(style: OverlayStyle, content: @Composable () -> Unit) {
    if (!style.ink.isOnPhoto) {
        content()
        return
    }
    Box(
        Modifier
            .background(FrameColors.PlateScrim, style.plateShape)
            .padding(horizontal = style.spacing, vertical = style.smallSpacing * 2),
    ) {
        content()
    }
}

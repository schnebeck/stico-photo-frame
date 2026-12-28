// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.calendar

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.domain.model.CalendarForm
import de.schnebeck.photoframe.domain.model.OverlaySettings
import de.schnebeck.photoframe.domain.slideshow.PageLayout
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import de.schnebeck.photoframe.ui.common.rememberSpecialDays
import de.schnebeck.photoframe.ui.overlay.CounterOverlay
import de.schnebeck.photoframe.ui.overlay.rememberFrameInfo

/** A panel this much wider than high has room for three columns. */
private const val THREE_COLUMNS_RATIO = 2.4f

/** A panel below the photo that is not wider than this has room for its parts below each other. */
private const val STACK_RATIO = 1.3f
private const val CALENDAR_SHARE_OF_TWO = 0.52f
private const val CALENDAR_SHARE_OF_THREE = 0.34f

/** Panel of the calendar page with time, date, weather, calendar and the next special day. */
@Composable
fun CalendarPanel(
    layout: PageLayout,
    pages: CalendarPages,
    settings: OverlaySettings,
    place: RoundPlace?,
    fadeMillis: Int,
) {
    val info = rememberFrameInfo()
    val now = rememberCurrentMinute()
    val days = rememberSpecialDays(info, now.toLocalDate())
    Crossfade(layout, animationSpec = tween(fadeMillis), label = "panel") { shown ->
        Box(Modifier.fillMaxSize()) {
            val content = PanelContent(settings, info, days, place, now, pages.style)
            val paper = Modifier.place(shown.panel).background(pages.paper)
            if (pages.form == CalendarForm.DAY_LINE) {
                Box(paper.padding(horizontal = pages.style.panelPadding)) { DayLinePanel(content, pages.dayLine) }
            } else {
                MonthSheet(content, pages.counterHeight, shown.isPanelBelow, paper.padding(pages.style.panelPadding))
            }
        }
    }
}

/** The line of the counter keeps its height while a photo without a number is on display. */
@Composable
private fun MonthSheet(content: PanelContent, counterHeight: Dp, isBelowPhoto: Boolean, modifier: Modifier) {
    Column(modifier) {
        Box(Modifier.height(counterHeight)) {
            content.place?.let { CounterOverlay(it, content.style) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            when {
                !isBelowPhoto || maxWidth / maxHeight < STACK_RATIO -> StackPanel(content, maxWidth)
                maxWidth / maxHeight < THREE_COLUMNS_RATIO -> TwoColumns(content, maxWidth, maxHeight)
                else -> ThreeColumns(content, maxWidth, maxHeight)
            }
        }
    }
}

/** Time and weather at the top, the next special day at the bottom; the month takes the space between them. */
@Composable
private fun StackPanel(content: PanelContent, width: Dp) {
    val top = listOfNotNull(content.clockField(), content.weatherField())
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(content.style.spacing)) {
        if (width >= content.style.pairWidth) {
            FieldRow(content, top)
        } else {
            PanelStack(content, top)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            PanelWideMonth(content, maxWidth, maxHeight)
        }
        PanelStack(content, listOfNotNull(content.eventField()))
    }
}

@Composable
private fun TwoColumns(content: PanelContent, width: Dp, height: Dp) {
    Row(
        Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).padding(end = content.style.spacing)) {
            PanelStack(
                content,
                listOfNotNull(content.clockField(), content.weatherField(), content.eventField()),
            )
        }
        PanelMonth(content, width * CALENDAR_SHARE_OF_TWO, height)
    }
}

@Composable
private fun ThreeColumns(content: PanelContent, width: Dp, height: Dp) {
    Row(
        Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(content.style.spacing * 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            PanelStack(content, listOfNotNull(content.clockField(), content.weatherField()))
        }
        PanelMonth(content, width * CALENDAR_SHARE_OF_THREE, height)
        Box(Modifier.weight(1f)) { PanelStack(content, listOfNotNull(content.eventField())) }
    }
}

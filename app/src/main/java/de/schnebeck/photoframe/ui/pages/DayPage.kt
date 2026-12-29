// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.SpecialDay
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.common.SwipeAxis
import de.schnebeck.photoframe.ui.common.eventTexts
import de.schnebeck.photoframe.ui.common.relativeDay
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.swipes
import java.time.LocalDate

/** Share of the leaf in the width beside the events, and in the height above them. */
private const val LEAF_WEIGHT = 0.7f
private const val TALL_LEAF_WEIGHT = 2f

/** One day as the leaf of a calendar on rings, beside it everything that makes the day special. */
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
    val turn = rememberLeafTurn()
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
        val leaf = @Composable { modifier: Modifier ->
            LeafColumn(shown, days, today, turn, style, modifier) { shown = it }
        }
        if (style.isWide) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(style.padding * 2)) {
                leaf(Modifier.weight(LEAF_WEIGHT).fillMaxHeight())
                Events(shown, day, days, today, style, turn.fade.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.padding)) {
                leaf(Modifier.weight(TALL_LEAF_WEIGHT).fillMaxWidth())
                Events(shown, day, days, today, style, turn.fade.weight(1f).fillMaxWidth())
            }
        }
    }
}

/**
 * Without a neighbour its place stays free, so that the other button does not move below the finger and
 * the leaf keeps its height.
 */
@Composable
private fun RowScope.NeighbourButton(label: Int, day: SpecialDay?, style: PageStyle, onDay: (LocalDate) -> Unit) {
    if (day == null) {
        Spacer(Modifier.weight(1f).height(style.buttonHeight))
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

/** The leaf, and below it how far away its day is. Up and down turns the leaf, one day at a time. */
@Composable
private fun LeafColumn(
    shown: LocalDate,
    days: SpecialDays,
    today: LocalDate,
    turn: LeafTurn,
    style: PageStyle,
    modifier: Modifier,
    onTurn: (LocalDate) -> Unit,
) {
    val turned = { swipe: Swipe ->
        val next = days.dateBeside(shown, swipe.step)
        if (next == null) {
            turn.nudge(shown)
        } else {
            turn.play(shown, next)
            onTurn(next)
        }
    }
    // The lifted leaf comes closer and reaches over what stands beside it
    Column(
        modifier.zIndex(1f),
        verticalArrangement = Arrangement.spacedBy(style.gap / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val leaf = Modifier.fillMaxWidth().weight(1f)
        val isMenu = LocalPageMenu.current
        CalendarLeaf(shown, days, turn, style, leaf.swipes(SwipeAxis.UPRIGHT, turned.takeIf { isMenu }))
        Text(relativeDay(today, shown), turn.fade, style = style.title, maxLines = 1)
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

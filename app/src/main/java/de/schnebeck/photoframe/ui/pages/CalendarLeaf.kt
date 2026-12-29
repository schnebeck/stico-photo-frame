// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.weekNumber
import java.time.DayOfWeek
import java.time.LocalDate

private val LeafPaper = Color(0xFFFFFDF8)
private val LeafInk = Color(0xFF2B2622)
private val LeafRed = Color(0xFF861610)

private const val UPRIGHT_DEGREES = 90f

/** Distance of the eye in heights of the leaf; from closer by, the lifted edge would grow too wide. */
private const val EYE_DISTANCE = 4f

/** Unit of the camera distance of a layer in pixels. */
private const val CAMERA_UNIT = 72f

/** The lifted leaf turns away from the light, and the one below lies in its shadow. */
private const val LIFTED_SHADE = 0.35f
private const val COVERED_SHADE = 0.25f

/** The leaf of [date] on its rings, and above it the one that [turn] moves. */
@Composable
fun CalendarLeaf(date: LocalDate, days: SpecialDays, turn: LeafTurn, style: PageStyle, modifier: Modifier) {
    val moving = turn.moving
    Box(modifier) {
        Box(Modifier.fillMaxSize().padding(top = style.ringRise)) {
            Leaf(moving?.below ?: date, days, style) {
                if (moving == null) 0f else (1f - moving.lift.value) * COVERED_SHADE
            }
            if (moving != null) {
                val lifted = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    cameraDistance = size.height * EYE_DISTANCE / CAMERA_UNIT
                    rotationX = moving.lift.value * UPRIGHT_DEGREES
                }
                Leaf(moving.date, days, style, lifted) { moving.lift.value * LIFTED_SHADE }
            }
        }
        LeafRings(style)
    }
}

@Composable
private fun Leaf(
    date: LocalDate,
    days: SpecialDays,
    style: PageStyle,
    modifier: Modifier = Modifier,
    shade: () -> Float,
) {
    val formats = rememberClockFormats()
    val week = weekNumber(date, LocalConfiguration.current.locales[0])
    val isRed = days.on(date)?.holidays?.isNotEmpty() == true || date.dayOfWeek == DayOfWeek.SUNDAY
    val ink = if (isRed) LeafRed else LeafInk
    val paper = modifier
        .fillMaxSize()
        .clip(style.leafShape)
        .background(LeafPaper)
        .drawWithContent {
            drawContent()
            drawRect(Color.Black, alpha = shade())
        }
    Column(paper, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = formats.month.format(date),
            modifier = Modifier
                .fillMaxWidth()
                .background(LeafRed)
                .padding(top = style.ringDepth + style.ringWire, bottom = style.gap / 2),
            style = style.title.copy(color = LeafPaper, textAlign = TextAlign.Center),
            maxLines = 1,
        )
        Text(
            text = stringResource(R.string.day_week, week),
            modifier = Modifier.padding(top = style.gap / 2),
            style = style.tileHint.copy(color = LeafInk),
            maxLines = 1,
        )
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(date.dayOfMonth.toString(), style = style.leafDay.copy(color = ink), maxLines = 1)
            Text(formats.weekday.format(date), style = style.title.copy(color = ink), maxLines = 1)
        }
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.standby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import java.time.LocalDateTime
import kotlin.random.Random

private const val FADE_MILLIS = 1_500
private const val MINUTES_PER_POSITION = 3
private const val MAX_BIAS = 0.6f
private val NightClockColor = Color(0xFF5C4A36)
private val NightClockSize = 88.sp

/** Black cover of the standby state, with a very dark clock if wanted. */
@Composable
fun StandbyOverlay(state: StandbyState, onWake: () -> Unit) {
    AnimatedVisibility(
        visible = state.isStandby,
        enter = fadeIn(tween(FADE_MILLIS)),
        exit = fadeOut(tween(FADE_MILLIS)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures { onWake() } },
        ) {
            if (state.showsClock) {
                NightClock()
            }
        }
    }
}

/** Changes its place every few minutes, so that the digits do not burn into the panel. */
@Composable
private fun NightClock() {
    val now = rememberCurrentMinute()
    val formats = rememberClockFormats()
    val alignment = remember(positionKey(now)) { positionFor(positionKey(now)) }
    Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
        Text(
            text = formats.time.format(now),
            color = NightClockColor,
            fontSize = NightClockSize,
            fontWeight = FontWeight.Light,
        )
    }
}

private fun positionKey(now: LocalDateTime): Int =
    now.toLocalTime().toSecondOfDay() / 60 / MINUTES_PER_POSITION

private fun positionFor(key: Int): BiasAlignment {
    val random = Random(key)
    return BiasAlignment(
        horizontalBias = random.nextDouble(-MAX_BIAS.toDouble(), MAX_BIAS.toDouble()).toFloat(),
        verticalBias = random.nextDouble(-MAX_BIAS.toDouble(), MAX_BIAS.toDouble()).toFloat(),
    )
}

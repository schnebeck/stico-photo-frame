// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.ui.theme.FrameColors
import kotlin.time.Duration
import kotlinx.coroutines.delay

val RunningLineHeight = 3.dp
private const val FADE_MILLIS = 600

/** The line grows in this many steps, but not faster than the shortest pause allows. */
private const val STEPS = 640
private const val MIN_PAUSE_MILLIS = 33L

/** Time a photo stays on display; the times count since the start of the device. */
data class SlideTimer(val startMillis: Long, val duration: Duration) {
    fun progress(nowMillis: Long): Float =
        ((nowMillis - startMillis).toFloat() / duration.inWholeMilliseconds).coerceIn(0f, 1f)
}

/**
 * Fine line that grows from photo to photo while the slideshow runs. If the slideshow is stopped,
 * [timer] is null and there is no line.
 */
@Composable
fun RunningLine(timer: SlideTimer?, modifier: Modifier) {
    val progress = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(timer) {
        if (timer == null) {
            return@LaunchedEffect
        }
        val pause = (timer.duration.inWholeMilliseconds / STEPS).coerceAtLeast(MIN_PAUSE_MILLIS)
        do {
            progress.floatValue = timer.progress(SystemClock.uptimeMillis())
            delay(pause)
        } while (progress.floatValue < 1f)
    }
    AnimatedVisibility(timer != null, modifier, fadeIn(tween(FADE_MILLIS)), fadeOut(tween(FADE_MILLIS))) {
        Spacer(
            Modifier.fillMaxWidth().height(RunningLineHeight).drawBehind {
                drawRect(FrameColors.Brass, size = Size(size.width * progress.floatValue, size.height))
            },
        )
    }
}

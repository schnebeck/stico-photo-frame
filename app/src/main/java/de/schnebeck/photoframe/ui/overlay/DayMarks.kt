// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import de.schnebeck.photoframe.ui.notes.SlipColors
import de.schnebeck.photoframe.ui.theme.FrameColors
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

private const val GLOW_PERIOD_MILLIS = 4_000L

/** The light changes so slowly that a few steps a second look smooth and spare the device. */
private const val GLOW_STEP_MILLIS = 60L
private const val GLOW_MINIMUM = 0.15f
private const val GLOW_ALPHA = 0.3f

/** The light consists of this many rings; each one covers half of its neighbour, which hides the steps. */
private const val GLOW_LAYERS = 7
private const val FRAME_DIVISOR = 13

/** Size of the note at a day, and the parts of it that stand out and that are cut off at the corner. */
private const val SLIP_SHARE = 0.36f
private const val SLIP_OVERHANG = 0.25f
private const val SLIP_FOLD = 0.35f
private const val SLIP_LINE_DIVISOR = 9

/** Yellow stroke of a text marker behind a day; days with different [seed] have different strokes. */
fun Modifier.textMarker(seed: Int): Modifier = drawWithCache {
    val stroke = MarkerStroke(seed)
    val firstPass = smoothPath(stroke.firstPass, size)
    val secondPass = smoothPath(stroke.secondPass, size)
    onDrawBehind {
        drawPath(firstPass, FrameColors.Marker)
        drawPath(secondPass, FrameColors.MarkerOverlap)
    }
}

/** Red frame around today, like the window that slides over a wall calendar, in a soft light. */
fun Modifier.todayFrame(color: Color, glow: State<Float>): Modifier = drawBehind {
    val line = size.minDimension / FRAME_DIVISOR
    for (layer in GLOW_LAYERS downTo 1) {
        val strength = 1f - layer / (GLOW_LAYERS + 1f)
        drawFrame(color.copy(alpha = GLOW_ALPHA * glow.value * strength * strength), line, layer * line / 2)
    }
    drawFrame(color, line, distance = 0f)
}

/** A sticky note at the upper right corner of a day that had one. Its outline shows it on every ground. */
fun Modifier.noteCorner(): Modifier = drawWithContent {
    drawContent()
    val side = size.minDimension * SLIP_SHARE
    val overhang = side * SLIP_OVERHANG
    val fold = side * SLIP_FOLD
    translate(size.width - side + overhang, -overhang) {
        val sheet = Path().apply {
            lineTo(side, 0f)
            lineTo(side, side - fold)
            lineTo(side - fold, side)
            lineTo(0f, side)
            close()
        }
        drawPath(sheet, SlipColors.Paper)
        drawPath(sheet, SlipColors.Muted, style = Stroke(side / SLIP_LINE_DIVISOR, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawFrame(color: Color, line: Float, distance: Float) = drawRoundRect(
    color = color,
    topLeft = Offset(-distance, -distance),
    size = Size(size.width + 2 * distance, size.height + 2 * distance),
    cornerRadius = CornerRadius(line + distance),
    style = Stroke(line),
)

/** Brightness that slowly rises and falls between a minimum and 1; steady if animations are off. */
@Composable
fun rememberGlow(): State<Float> = produceState(GLOW_MINIMUM) {
    if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) {
        return@produceState
    }
    val start = SystemClock.uptimeMillis()
    while (true) {
        val phase = (SystemClock.uptimeMillis() - start) % GLOW_PERIOD_MILLIS / GLOW_PERIOD_MILLIS.toFloat()
        val wave = (1 - cos(2 * PI * phase).toFloat()) / 2
        value = GLOW_MINIMUM + (1 - GLOW_MINIMUM) * wave
        delay(GLOW_STEP_MILLIS)
    }
}

/** Closed line through the middle of all sides of an outline given in shares of [size]. */
private fun smoothPath(outline: List<Offset>, size: Size): Path {
    val points = outline.map { Offset(it.x * size.width, it.y * size.height) }
    val path = Path()
    points.forEachIndexed { index, point ->
        val next = points[(index + 1) % points.size]
        val middle = (point + next) / 2f
        if (index == 0) {
            path.moveTo(middle.x, middle.y)
        } else {
            path.quadraticTo(point.x, point.y, middle.x, middle.y)
        }
    }
    val first = points.first()
    val end = (first + points[1]) / 2f
    path.quadraticTo(first.x, first.y, end.x, end.y)
    path.close()
    return path
}

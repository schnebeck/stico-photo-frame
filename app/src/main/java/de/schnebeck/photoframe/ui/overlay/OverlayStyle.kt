// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.schnebeck.photoframe.ui.theme.FrameColors

/** Shorter edge of the display the text sizes are made for, a 10 inch tablet. */
private val ReferenceEdge = 800.dp
private const val MIN_SCALE = 0.6f
private const val MAX_SCALE = 1.6f
private const val SHADOW_BLUR = 10f
private const val SHADOW_OFFSET = 1.5f

/** Text sizes and spaces of the overlays, adapted to the size of the display. */
@Immutable
class OverlayStyle(private val scale: Float, val ink: Ink) {
    val padding: Dp = 28.dp * scale
    val spacing: Dp = 16.dp * scale
    val smallSpacing: Dp = 6.dp * scale
    val iconSize: Dp = 72.dp * scale
    val outlineWidth: Dp = 3.5.dp * scale
    val plateShape = RoundedCornerShape(18.dp * scale)

    val calendarCell: Dp = 36.dp * scale
    val maxCalendarCell: Dp = 70.dp * scale
    val minPanelWidth: Dp = 330.dp * scale
    val minPanelHeight: Dp = 290.dp * scale

    /** Room for time, weather and event below each other beside the month. */
    val stackPanelHeight: Dp = 390.dp * scale

    /** Room for time and weather side by side. */
    val pairWidth: Dp = 590.dp * scale

    /** Line of the counter at the top of the month sheet. */
    val counterHeight: Dp = 24.dp * scale
    val minCalendarCell: Dp = 30.dp * scale

    /** Row with month, weekday and time above the day line. */
    val lineTitleHeight: Dp = 56.dp * scale
    val lineBottomSpace: Dp = 10.dp * scale
    val panelPadding: Dp = 20.dp * scale
    val photoMargin: Dp = 16.dp * scale
    val wordPadding: Dp = 7.dp * scale

    /** Distance between the plate of a word and the next word; the active word grows into it. */
    val wordGap: Dp = 4.dp * scale

    /** Time and temperature, the largest information beside the photo. */
    val primary = text(58f, FontWeight.Medium)

    /** Date, sky and distance of a special day, readable from an armchair. */
    val secondary = text(29f, FontWeight.Medium)
    val event = text(32f, FontWeight.Bold)
    val origin = text(16f, FontWeight.Normal)
    val caption = text(25f, FontWeight.Medium).copy(shadow = null, textAlign = TextAlign.Center)

    val lineTitle = text(28f, FontWeight.Medium)
    val lineTime = text(34f, FontWeight.Medium)
    val counter = text(18f, FontWeight.Normal).copy(color = ink.muted)
    val pictureTitle = text(21f, FontWeight.Medium).copy(textAlign = TextAlign.Center)
    val sceneOrigin = text(24f, FontWeight.Medium)

    /** The same sizes on a plate in the accent colour. */
    fun onBrass() = OverlayStyle(scale, Ink.OnBrass)

    /** Letters in a month whose days take up squares with the edge [cell]. */
    fun calendarText(cell: Dp): TextStyle = letters(cell.value * DAY_SHARE, FontWeight.Normal)

    fun calendarTitle(cell: Dp): TextStyle = letters(cell.value * TITLE_SHARE, FontWeight.Medium)

    /** The longer a quote, the smaller its letters. */
    fun sceneQuote(length: Int): TextStyle = when {
        length <= SHORT_QUOTE -> text(58f, FontWeight.Bold)
        length <= MEDIUM_QUOTE -> text(46f, FontWeight.Bold)
        else -> text(35f, FontWeight.Bold)
    }

    private fun text(size: Float, weight: FontWeight) = letters(size * scale, weight)

    private fun letters(size: Float, weight: FontWeight) = TextStyle(
        color = ink.text,
        fontSize = size.sp,
        lineHeight = (size * LINE_HEIGHT).sp,
        fontWeight = weight,
        shadow = photoShadow.takeIf { ink.isOnPhoto },
    )

    companion object {
        private const val LINE_HEIGHT = 1.3f
        private const val SHORT_QUOTE = 70
        private const val MEDIUM_QUOTE = 150

        private const val DAY_SHARE = 0.55f
        private const val TITLE_SHARE = 0.72f
        private val photoShadow = Shadow(FrameColors.TextShadow, Offset(SHADOW_OFFSET, SHADOW_OFFSET), SHADOW_BLUR)

        fun of(width: Dp, height: Dp, ink: Ink = Ink.OnPhoto): OverlayStyle {
            val edge = minOf(width, height)
            return OverlayStyle((edge / ReferenceEdge).coerceIn(MIN_SCALE, MAX_SCALE), ink)
        }
    }
}

/** Text of an overlay; cut with an ellipsis after [maxLines]. */
@Composable
fun OverlayText(text: String, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) {
    Text(text, modifier, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

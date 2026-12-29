// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.schnebeck.photoframe.domain.model.CalendarPaper
import de.schnebeck.photoframe.ui.station.StationColors
import de.schnebeck.photoframe.ui.theme.FrameColors

/** Colours of a page; texts have a contrast of at least 7 to 1. */
@Immutable
class PageColors(
    val ground: Color,
    val text: Color,
    val muted: Color,
    val button: Color,
    /** Holidays. */
    val red: Color,
) {
    /** Ground and buttons change places on the shelf, which sets it apart from the rest. */
    fun onShelf() = PageColors(ground = button, text = text, muted = muted, button = ground, red = red)

    companion object {
        private val Light = PageColors(
            ground = FrameColors.CalendarPaper,
            text = Color(0xFF2B2622),
            muted = Color(0xFF463E37),
            button = Color(0xFFE6DDCB),
            red = Color(0xFF861610),
        )
        private val Dark = PageColors(
            ground = FrameColors.Panel,
            text = FrameColors.Paper,
            muted = Color(0xFFCCC9C1),
            button = Color(0xFF2C363C),
            red = FrameColors.Alert,
        )
        val Station = PageColors(
            ground = StationColors.Ground,
            text = FrameColors.Paper,
            muted = StationColors.Label,
            button = Color(0xFF1E272D),
            red = FrameColors.Alert,
        )

        fun of(paper: CalendarPaper): PageColors = if (paper == CalendarPaper.LIGHT) Light else Dark
    }
}

/** Sizes of the pages a tap opens, made for a 10 inch tablet and scaled to every other display. */
@Immutable
class PageStyle(
    private val scale: Float,
    val isWide: Boolean,
    val colors: PageColors,
    /** The page has no buttons, and nothing on it looks like one. */
    val isPicture: Boolean = false,
) {
    val padding: Dp = 32.dp * scale
    val gap: Dp = 20.dp * scale

    /** Distance to the edge of a tile; a picture has no tiles. */
    val tilePadding: Dp = if (isPicture) 0.dp else gap

    /** 20 millimetres on the reference display, the size from which older hands hit reliably. */
    val buttonHeight: Dp = 128.dp * scale
    val icon: Dp = 52.dp * scale
    val largeIcon: Dp = 112.dp * scale
    val hugeIcon: Dp = 190.dp * scale
    val smallIcon: Dp = 36.dp * scale
    val chosenBorder: Dp = 6.dp * scale

    /** Margin of a note, and the size of its folded corner. */
    val slipPadding: Dp = 22.dp * scale

    /** How far a loose note stands off from what lies below it. */
    val slipHeight: Dp = 6.dp * scale
    val listRow: Dp = 62.dp * scale

    /** One line below a photo. */
    val captionHeight: Dp = 38.dp * scale
    val shape = RoundedCornerShape(18.dp * scale)
    val leafShape = RoundedCornerShape(8.dp * scale)

    /** Rings of the calendar leaf: their way above its edge, down to the holes, and from one to the next. */
    val ringRise: Dp = 18.dp * scale
    val ringDepth: Dp = 20.dp * scale
    val ringDistance: Dp = 36.dp * scale
    val ringWire: Dp = 10.dp * scale

    val title = text(44f, FontWeight.Bold)
    val tile = text(40f, FontWeight.Bold)
    val body = text(34f, FontWeight.Medium)
    val button = text(29f, FontWeight.Bold)
    val hint = text(25f, FontWeight.Medium)
    val tileHint = text(30f, FontWeight.Medium)
    val source = text(18f, FontWeight.Normal)
    val number = text(56f, FontWeight.Bold)
    val temperature = text(170f, FontWeight.Medium)
    val clock = text(104f, FontWeight.Medium)
    val sky = text(84f, FontWeight.Medium)
    val leafDay = text(230f, FontWeight.Bold)

    /** Letters of the headlines and of the notes from large to small; the first ones that fit are used. */
    val headlines = listOf(46f, 42f, 38f, 34f, 30f, 27f, 24f).map { text(it, FontWeight.Bold) }
    val notes = listOf(80f, 68f, 58f, 50f, 42f, 36f, 30f, 26f, 22f).map { text(it, FontWeight.Medium) }

    /** Easy to read from an armchair. Notes that need smaller letters beside others move to the next page. */
    val comfortableNote = text(42f, FontWeight.Medium)

    /** The fewer events a day has, the larger they stand. */
    fun event(count: Int): TextStyle = when {
        count <= FEW_EVENTS -> text(50f, FontWeight.Bold)
        count <= SEVERAL_EVENTS -> text(38f, FontWeight.Bold)
        else -> text(30f, FontWeight.Bold)
    }

    private fun text(size: Float, weight: FontWeight) = TextStyle(
        color = colors.text,
        fontSize = (size * scale).sp,
        lineHeight = (size * scale * LINE_HEIGHT).sp,
        fontWeight = weight,
    )

    companion object {
        private const val LINE_HEIGHT = 1.2f
        private const val FEW_EVENTS = 2
        private const val SEVERAL_EVENTS = 4
        private const val MIN_SCALE = 0.4f
        private const val MAX_SCALE = 1.8f

        /** The place of the buttons goes to the content. */
        private const val PICTURE_SCALE = 1.22f
        private val LongEdge = 1280.dp
        private val ShortEdge = 800.dp

        fun of(width: Dp, height: Dp, colors: PageColors, isPicture: Boolean = false): PageStyle {
            val fitting = minOf(maxOf(width, height) / LongEdge, minOf(width, height) / ShortEdge)
            val scale = fitting.coerceIn(MIN_SCALE, MAX_SCALE) * if (isPicture) PICTURE_SCALE else 1f
            return PageStyle(scale, width > height, colors, isPicture)
        }
    }
}

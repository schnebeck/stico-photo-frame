// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.station

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.schnebeck.photoframe.ui.theme.FrameColors

/** Colours of the values, one for each kind of measurement as on the display of a weather station. */
object StationColors {
    val Ground = Color(0xFF07090B)
    val Tile = Color(0xFF12181C)
    val Label = Color(0xFFA9B5BC)
    val Temperature = Color(0xFFFFC76B)
    val Warm = Color(0xFFFF9B73)
    val Water = Color(0xFF5FD0E0)
    val Pressure = Color(0xFFC3B2FF)
    val Wind = Color(0xFFA6E3A1)
    val Sun = FrameColors.Brass
}

/** Sizes in a tile of the weather station, adapted to the space it has. */
@Immutable
class StationStyle(private val scale: Float) {
    val gap: Dp = 12.dp * scale
    val tilePadding: Dp = 18.dp * scale
    val tileShape = RoundedCornerShape(16.dp * scale)
    val smallIcon: Dp = 40.dp * scale

    val value = text(68f, FrameColors.Paper, FontWeight.Medium)
    val label = text(28f, StationColors.Label, FontWeight.Medium)

    private fun text(size: Float, color: Color, weight: FontWeight) = TextStyle(
        color = color,
        fontSize = (size * scale).sp,
        lineHeight = (size * scale * LINE_HEIGHT).sp,
        fontWeight = weight,
        // Digits of the same width keep a changing value in its place
        fontFeatureSettings = "tnum",
    )

    companion object {
        private const val LINE_HEIGHT = 1.2f
        private const val MIN_SCALE = 0.42f
        private const val MAX_SCALE = 1.8f
        private val TileWidth = 360.dp
        private val TileHeight = 230.dp

        fun of(width: Dp, height: Dp) =
            StationStyle(minOf(width / TileWidth, height / TileHeight).coerceIn(MIN_SCALE, MAX_SCALE))
    }
}

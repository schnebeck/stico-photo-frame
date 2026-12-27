// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoDateMode
import de.schnebeck.photoframe.ui.common.ClockFormats
import de.schnebeck.photoframe.ui.common.rememberClockFormats

private const val CAPTION_LINES = 3
private const val CAPTION_FADE_MILLIS = 800
private val OutlineColor = Color(0xE6000000)

/** Caption of the current slide; the texts of a pair stand in the order of the photos. */
@Composable
fun CaptionOverlay(photos: List<Photo>, dateMode: PhotoDateMode, style: OverlayStyle) {
    val formats = rememberClockFormats()
    val separator = stringResource(R.string.overlay_caption_separator)
    val text = photos.mapNotNull { captionOf(it, dateMode, formats, separator) }
        .distinct()
        .joinToString(separator)
    Crossfade(text, animationSpec = tween(CAPTION_FADE_MILLIS), label = "caption") { shown ->
        if (shown.isNotEmpty()) {
            OutlinedText(shown, style)
        }
    }
}

/** Description of a photo and the month it was taken in; null if there is nothing to say. */
fun captionOf(photo: Photo, mode: PhotoDateMode, formats: ClockFormats, separator: String): String? {
    val date = photo.takenAt?.let(formats.month::format)
    return when (mode) {
        PhotoDateMode.OFF -> photo.caption
        PhotoDateMode.WITHOUT_CAPTION -> photo.caption ?: date
        PhotoDateMode.ALWAYS -> listOfNotNull(photo.caption, date).joinToString(separator).ifEmpty { null }
    }
}

/** White text over its own dark outline, readable on any photo without a plate. */
@Composable
private fun OutlinedText(text: String, style: OverlayStyle) {
    val stroke = with(LocalDensity.current) {
        Stroke(width = style.outlineWidth.toPx(), join = StrokeJoin.Round)
    }
    Box {
        OverlayText(
            text = text,
            style = style.caption.copy(color = OutlineColor, drawStyle = stroke),
            modifier = Modifier.clearAndSetSemantics {},
            maxLines = CAPTION_LINES,
        )
        OverlayText(text, style.caption, maxLines = CAPTION_LINES)
    }
}

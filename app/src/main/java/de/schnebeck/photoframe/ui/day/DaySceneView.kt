// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.day

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.DayPicture
import de.schnebeck.photoframe.ui.overlay.OverlayStyle
import de.schnebeck.photoframe.ui.overlay.OverlayText

private const val TITLE_LINES = 2
private val BackdropShade = Color(0xFF6E6E6E)
private val QuoteVeil = Color.Black.copy(alpha = 0.55f)
private val CreditShade = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)))
private val fadeSpec = tween<Float>(DayScenePlayer.FADE_TIME.inWholeMilliseconds.toInt())

/**
 * Quote and picture of the day. The scene runs by itself like a film; the controls do not hold it up.
 */
@Composable
fun DaySceneView(scene: DayScene?) {
    // The last moment stays on display while the page fades out
    var latest by remember { mutableStateOf(scene) }
    if (scene != null && scene != latest) {
        latest = scene
    }
    latest?.let { Scene(it) }
}

@Composable
private fun Scene(scene: DayScene) {
    val quoteAlpha = animateFloatAsState(if (scene.showsQuote) 1f else 0f, fadeSpec, label = "quote")
    val quoteLayer = Modifier.graphicsLayer { alpha = quoteAlpha.value }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val style = OverlayStyle.of(maxWidth, maxHeight)
        scene.picture?.let { PictureGround(it) }
        Box(quoteLayer.fillMaxSize().background(QuoteVeil))
        Column(Modifier.fillMaxSize()) {
            Box(quoteLayer.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                QuoteWords(scene, style)
            }
            scene.picture?.let { PictureCredits(it.about, style) }
        }
    }
}

/** A picture that nearly has the format of the display fills it, any other one is shown whole. */
@Composable
private fun PictureGround(picture: LoadedDayPicture) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (!picture.fillsDisplay) {
            picture.backdrop?.let { backdrop ->
                Image(
                    bitmap = backdrop,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.tint(BackdropShade, BlendMode.Modulate),
                )
            }
        }
        Image(
            bitmap = picture.image,
            contentDescription = picture.about.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = if (picture.fillsDisplay) ContentScale.Crop else ContentScale.Fit,
        )
    }
}

/** Title and origin; they stay readable during the whole scene. */
@Composable
private fun PictureCredits(picture: DayPicture, style: OverlayStyle) {
    Column(
        Modifier.fillMaxWidth().background(CreditShade).padding(style.padding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        picture.title?.let { OverlayText(it, style.pictureTitle, maxLines = TITLE_LINES) }
        val separator = stringResource(R.string.overlay_caption_separator)
        OverlayText(picture.credits.joinToString(separator), style.origin)
    }
}

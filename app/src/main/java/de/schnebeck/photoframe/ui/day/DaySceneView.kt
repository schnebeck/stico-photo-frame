// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.day

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.DayPicture
import de.schnebeck.photoframe.ui.overlay.OverlayStyle
import de.schnebeck.photoframe.ui.overlay.OverlayText
import de.schnebeck.photoframe.ui.pages.BackButton
import de.schnebeck.photoframe.ui.pages.BigButton
import de.schnebeck.photoframe.ui.pages.LocalPageMenu
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PageStyle

private const val TITLE_LINES = 2
private val BackdropShade = Color(0xFF6E6E6E)
private val QuoteVeil = Color.Black.copy(alpha = 0.55f)
private val CreditShade = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)))
private val fadeSpec = tween<Float>(DayScenePlayer.FADE_TIME.inWholeMilliseconds.toInt())

/**
 * Quote and picture of the day. The scene runs by itself like a film; the menu comes and goes below
 * the quote without holding it up.
 */
@Composable
fun DaySceneView(scene: DayScene?, onRepeat: () -> Unit, onClose: () -> Unit) {
    // The last moment stays on display while the page fades out
    var latest by remember { mutableStateOf(scene) }
    if (scene != null && scene != latest) {
        latest = scene
    }
    latest?.let { Scene(it, onRepeat, onClose) }
}

@Composable
private fun Scene(scene: DayScene, onRepeat: () -> Unit, onClose: () -> Unit) {
    val quoteAlpha = animateFloatAsState(if (scene.showsQuote) 1f else 0f, fadeSpec, label = "quote")
    val quoteLayer = Modifier.graphicsLayer { alpha = quoteAlpha.value }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val style = OverlayStyle.of(maxWidth, maxHeight)
        val pageStyle = remember(maxWidth, maxHeight) { PageStyle.of(maxWidth, maxHeight, PageColors.Station) }
        scene.picture?.let { PictureGround(it) }
        Box(quoteLayer.fillMaxSize().background(QuoteVeil))
        Column(Modifier.fillMaxSize()) {
            Box(quoteLayer.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                QuoteWords(scene, style)
            }
            AnimatedVisibility(
                visible = LocalPageMenu.current,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) { SceneButtons(pageStyle, onRepeat, onClose) }
            scene.picture?.let { PictureCredits(it.about, style) }
        }
    }
}

@Composable
private fun SceneButtons(style: PageStyle, onRepeat: () -> Unit, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = style.padding, vertical = style.gap),
        horizontalArrangement = Arrangement.spacedBy(style.gap),
    ) {
        BigButton(stringResource(R.string.quote_repeat), style, onRepeat, Modifier.weight(1f), CoreR.drawable.ic_quote)
        BackButton(style, onClose, Modifier.weight(1f))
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

/** Title, artist and licence; they stay readable during the whole scene. */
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

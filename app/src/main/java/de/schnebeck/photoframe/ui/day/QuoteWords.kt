// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.day

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import de.schnebeck.photoframe.ui.overlay.OverlayStyle
import de.schnebeck.photoframe.ui.theme.FrameColors

private const val QUOTE_WIDTH = 0.86f
private const val ACTIVE_SCALE = 1.05f
private const val WAITING_ALPHA = 0.45f
private const val CORNER_PERCENT = 28

/** All words of the quote; the active one stands out on a coloured plate. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuoteWords(scene: DayScene, style: OverlayStyle) {
    val quote = scene.quote ?: return
    val textStyle = style.sceneQuote(quote.text.length)
    Column(
        Modifier.fillMaxWidth(QUOTE_WIDTH).clearAndSetSemantics { contentDescription = quote.text },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(style.spacing),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.spacedBy(style.smallSpacing),
        ) {
            scene.words.forEachIndexed { index, word ->
                Word(word, isActive = index == scene.activeWord, isWaiting = index > scene.activeWord, textStyle, style)
            }
        }
        quote.origin?.let { origin ->
            val alpha by animateFloatAsState(if (scene.isRead) 1f else 0f, label = "origin")
            Text(origin, Modifier.graphicsLayer { this.alpha = alpha }, style = style.sceneOrigin)
        }
    }
}

@Composable
private fun Word(text: String, isActive: Boolean, isWaiting: Boolean, textStyle: TextStyle, style: OverlayStyle) {
    val scale by animateFloatAsState(
        targetValue = if (isActive) ACTIVE_SCALE else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "scale",
    )
    val plate by animateColorAsState(if (isActive) FrameColors.Brass else Color.Transparent, label = "plate")
    val color by animateColorAsState(if (isActive) FrameColors.OnBrass else Color.White, label = "text")
    val alpha by animateFloatAsState(if (isWaiting) WAITING_ALPHA else 1f, label = "alpha")
    Text(
        text = text,
        modifier = Modifier
            .padding(horizontal = style.wordGap)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .background(plate, RoundedCornerShape(CORNER_PERCENT))
            .padding(horizontal = style.wordPadding),
        style = if (isActive) textStyle.copy(color = color, shadow = null) else textStyle.copy(color = color),
    )
}

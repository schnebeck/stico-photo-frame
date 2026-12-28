// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.calendar.place
import de.schnebeck.photoframe.ui.common.PhotoThumbnail
import de.schnebeck.photoframe.ui.pages.ButtonText
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.PageStyle
import de.schnebeck.photoframe.ui.pages.tile

private const val CHANGE_MILLIS = 250

/** Progress of the lift at which they start, so that the photo has made room before they arrive. */
private const val ARRIVAL_START = 0.4f

/** The photos before and after the one on display. They come in from the edges and lead there. */
@Composable
fun Neighbours(content: ControlsContent, plan: ControlsPlan, width: Dp, lift: () -> Float, actions: FrameActions) {
    val previousWay = -(plan.previous.left + plan.previous.width)
    val nextWay = width.value - plan.next.left
    Neighbour(content.previous, plan.style, Modifier.place(plan.previous).comesFrom(previousWay, lift), false) {
        actions.browse(isForward = false)
    }
    Neighbour(content.next, plan.style, Modifier.place(plan.next).comesFrom(nextWay, lift), true) {
        actions.browse(isForward = true)
    }
}

private fun Modifier.comesFrom(way: Float, lift: () -> Float): Modifier =
    graphicsLayer {
        val arrived = ((lift() - ARRIVAL_START) / (1f - ARRIVAL_START)).coerceAtLeast(0f)
        translationX = (way * (1f - arrived)).dp.toPx()
    }

@Composable
private fun Neighbour(slide: Slide?, style: PageStyle, modifier: Modifier, isNext: Boolean, onClick: () -> Unit) {
    Crossfade(slide, modifier, tween(CHANGE_MILLIS), label = "neighbour") { shown ->
        val label = stringResource(if (isNext) R.string.action_next else R.string.action_previous)
        when {
            shown == null -> Unit
            style.isWide -> Pictures(
                shown,
                style,
                Modifier.fillMaxSize().clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
            )
            else -> NamedNeighbour(shown, label, style, isNext, onClick)
        }
    }
}

@Composable
private fun Pictures(slide: Slide, style: PageStyle, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(style.gap / 2)) {
        slide.photos.forEach { PhotoThumbnail(it, Modifier.weight(1f).fillMaxHeight()) }
    }
}

/** Without a button in the bar, the picture itself says where it leads. */
@Composable
private fun NamedNeighbour(slide: Slide, label: String, style: PageStyle, isNext: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().tile(style, onClick).padding(style.gap / 2),
        verticalArrangement = Arrangement.spacedBy(style.gap / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Pictures(slide, style, Modifier.fillMaxWidth().weight(1f))
        Row(
            horizontalArrangement = Arrangement.spacedBy(style.gap / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isNext) {
                Icon(painterResource(R.drawable.ic_previous), null, Modifier.size(style.smallIcon), style.colors.text)
            }
            ButtonText(label, style.button)
            if (isNext) {
                Icon(painterResource(R.drawable.ic_next), null, Modifier.size(style.smallIcon), style.colors.text)
            }
        }
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import de.schnebeck.photoframe.ui.common.Swipe
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Part of its width that new content moves until it has arrived. */
private const val ARRIVAL_SHARE = 0.25f

/** At the end of a list the content only gives way a little, as part of the way of new content. */
private const val END_NUDGE = -0.15f

/** Shows after a swipe where the new content comes from. The buttons below it stay where they are. */
@Stable
class PageTurn(private val scope: CoroutineScope) {
    /** 1 or -1 on the side the content comes from, and 0 when it has arrived. */
    private val way = Animatable(0f)

    val modifier = Modifier.graphicsLayer {
        translationX = way.value * ARRIVAL_SHARE * size.width
        alpha = 1f - abs(way.value)
    }

    fun play(swipe: Swipe, leadsSomewhere: Boolean) {
        scope.launch {
            way.snapTo(swipe.step * if (leadsSomewhere) 1f else END_NUDGE)
            way.animateTo(0f, tween(OpenPage.FADE_MILLIS))
        }
    }
}

@Composable
fun rememberPageTurn(): PageTurn {
    val scope = rememberCoroutineScope()
    return remember(scope) { PageTurn(scope) }
}

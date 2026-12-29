// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val TURN_MILLIS = 600
private const val NUDGE_MILLIS = 160

/** How far the leaf gives way where no other day follows. */
private const val NUDGE_LIFT = 0.14f

/** The leaf of [date] on its way over the rings, and the day of the leaf that it covers or uncovers. */
@Stable
class MovingLeaf(val date: LocalDate, val below: LocalDate, private val start: Float, private val end: Float) {
    /** 0 while the leaf hangs down, and 1 when it stands upright on the rings, seen from its edge. */
    val lift = Animatable(start)

    /** Part of the way that lies behind the leaf. A leaf that returns to its place has none before it. */
    val arrival: Float
        get() = if (start == end) 1f else abs(lift.value - start) / abs(end - start)
}

/**
 * Turns the leaf of the calendar over its rings. The leaf of the earlier day lies on top, so it is the
 * one that moves: up and away to the next day, back down to the day before.
 */
@Stable
class LeafTurn(private val scope: CoroutineScope) {
    var moving: MovingLeaf? by mutableStateOf(null)
        private set
    private var job: Job? = null

    /** Lets everything that describes the new day appear together with its leaf. */
    val fade = Modifier.graphicsLayer { alpha = moving?.arrival ?: 1f }

    fun play(from: LocalDate, to: LocalDate) {
        if (to > from) {
            move(MovingLeaf(date = from, below = to, start = 0f, end = 1f)) {
                it.lift.animateTo(1f, tween(TURN_MILLIS, easing = FastOutLinearInEasing))
            }
        } else {
            move(MovingLeaf(date = to, below = from, start = 1f, end = 0f)) {
                it.lift.animateTo(0f, tween(TURN_MILLIS, easing = LinearOutSlowInEasing))
            }
        }
    }

    /** The leaf of the first or last day only gives way a little. */
    fun nudge(date: LocalDate) = move(MovingLeaf(date, below = date, start = 0f, end = 0f)) {
        it.lift.animateTo(NUDGE_LIFT, tween(NUDGE_MILLIS))
        it.lift.animateTo(0f, tween(NUDGE_MILLIS))
    }

    /** The leaf of a quick second turn takes the place of the first one. */
    private fun move(leaf: MovingLeaf, motion: suspend (MovingLeaf) -> Unit) {
        job?.cancel()
        moving = leaf
        job = scope.launch {
            motion(leaf)
            moving = null
        }
    }
}

@Composable
fun rememberLeafTurn(): LeafTurn {
    val scope = rememberCoroutineScope()
    return remember(scope) { LeafTurn(scope) }
}

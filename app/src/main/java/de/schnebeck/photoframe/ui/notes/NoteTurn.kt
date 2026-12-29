// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import de.schnebeck.photoframe.ui.common.Swipe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val TURN_MILLIS = 450

/**
 * Leafs through a stack of [size] notes that has no end: the note taken off the top goes below the
 * others, and back it comes from there.
 */
@Stable
class NoteTurn(private val scope: CoroutineScope, private val size: Int) {
    /** The note that lies on top, or that is on its way to or from there. */
    var first by mutableIntStateOf(0)
        private set

    /** The note to read as soon as the stack is at rest. */
    var target by mutableIntStateOf(0)
        private set

    /** 0 while [first] lies on the stack, and 1 when it is gone and the next one lies on top. */
    val lift = Animatable(0f)
    private var job: Job? = null

    fun play(swipe: Swipe) {
        job?.cancel()
        // A quick second turn begins where the first one would have ended
        val top = target
        target = (top + swipe.step).mod(size)
        val moving = if (swipe.isForward) top else target
        job = scope.launch {
            lift.snapTo(if (swipe.isForward) 0f else 1f)
            first = moving
            lift.animateTo(if (swipe.isForward) 1f else 0f, tween(TURN_MILLIS, easing = FastOutSlowInEasing))
            first = target
            lift.snapTo(0f)
        }
    }
}

@Composable
fun rememberNoteTurn(notes: Any, size: Int): NoteTurn {
    val scope = rememberCoroutineScope()
    return remember(scope, notes) { NoteTurn(scope, size) }
}

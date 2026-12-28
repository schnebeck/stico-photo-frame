// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Way of the finger, 15 mm on the glass, that makes a swipe. The tap of an unsteady hand stays below it. */
private val SwipeDistance = 96.dp

/** A swipe goes at least this many times further sideways than up or down. */
private const val FLATNESS = 2

/** A movement of the finger that turns to what comes before or after. */
enum class Swipe(val step: Int) {
    /** To the left, as if the finger pulled in what comes next. */
    FORWARD(1),
    BACK(-1),
    ;

    val isForward: Boolean
        get() = this == FORWARD
}

/** What a finger does that has left its starting point. */
sealed interface Movement {
    data class Sideways(val swipe: Swipe) : Movement

    data object Other : Movement

    companion object {
        /** Returns null as long as the finger is so close to its starting point that it may still be a tap. */
        fun of(x: Float, y: Float, distance: Float): Movement? = when {
            abs(x) < distance && abs(y) < distance / FLATNESS -> null
            abs(x) < FLATNESS * abs(y) -> Other
            else -> Sideways(if (x < 0) Swipe.FORWARD else Swipe.BACK)
        }
    }
}

/** The element that a swipe leads to from [current], or null at the end of the list. */
fun <T> List<T>.beside(current: T, swipe: Swipe): T? =
    indexOf(current).takeIf { it >= 0 }?.let { getOrNull(it + swipe.step) }

/**
 * Turns to what comes before or after. A finger that swipes does nothing else; every other touch goes on
 * to the content. Without an [action], swipes mean nothing here.
 */
@Composable
fun Modifier.swipes(action: ((Swipe) -> Unit)?): Modifier {
    val latest by rememberUpdatedState(action)
    if (action == null) {
        return this
    }
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            awaitSwipe(down)?.let { swipe ->
                latest?.invoke(swipe)
                consumeRest()
            }
        }
    }
}

/** Follows the finger until it has swiped. Returns null if it does something else or a second one comes. */
suspend fun AwaitPointerEventScope.awaitSwipe(down: PointerInputChange): Swipe? {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val finger = event.changes.singleOrNull()?.takeIf { it.id == down.id && it.pressed } ?: return null
        val way = finger.position - down.position
        when (val movement = Movement.of(way.x, way.y, SwipeDistance.toPx())) {
            null -> Unit
            Movement.Other -> return null
            is Movement.Sideways -> {
                finger.consume()
                return movement.swipe
            }
        }
    }
}

/** Keeps buttons below the finger from taking its end for a tap. */
private suspend fun AwaitPointerEventScope.consumeRest() {
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}

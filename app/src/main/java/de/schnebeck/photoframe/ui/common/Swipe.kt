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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Way of the finger, 15 mm on the glass, that makes a swipe. The tap of an unsteady hand stays below it. */
private val SwipeDistance = 96.dp

/** A swipe goes at least this many times further along its axis than across. */
private const val FLATNESS = 2

/** A movement of the finger that turns to what comes before or after. */
enum class Swipe(val step: Int) {
    /** To the left or up, as if the finger pulled in what comes next. */
    FORWARD(1),
    BACK(-1),
    ;

    val isForward: Boolean
        get() = this == FORWARD
}

/** The two ways of the finger that can mean a swipe. */
enum class SwipeAxis {
    SIDEWAYS,
    UPRIGHT,
    ;

    fun movement(way: Offset, distance: Float): Movement? = when (this) {
        SIDEWAYS -> Movement.of(way.x, way.y, distance)
        UPRIGHT -> Movement.of(way.y, way.x, distance)
    }
}

/** What a finger does that has left its starting point. */
sealed interface Movement {
    data class Along(val swipe: Swipe) : Movement

    data object Other : Movement

    companion object {
        /** Returns null as long as the finger is so close to its starting point that it may still be a tap. */
        fun of(along: Float, across: Float, distance: Float): Movement? = when {
            abs(along) < distance && abs(across) < distance / FLATNESS -> null
            abs(along) < FLATNESS * abs(across) -> Other
            else -> Along(if (along < 0) Swipe.FORWARD else Swipe.BACK)
        }
    }
}

/** The element that a swipe leads to from [current], or null at the end of the list. */
fun <T> List<T>.beside(current: T, swipe: Swipe): T? =
    indexOf(current).takeIf { it >= 0 }?.let { getOrNull(it + swipe.step) }

/**
 * Turns to what comes before or after. A finger that swipes does nothing else; every other touch goes on
 * to the content. Without an [action], swipes mean nothing here, and none that begins where [isTaken]
 * says so.
 */
@Composable
fun Modifier.swipes(
    axis: SwipeAxis = SwipeAxis.SIDEWAYS,
    isTaken: (Offset) -> Boolean = { false },
    action: ((Swipe) -> Unit)?,
): Modifier {
    val latest by rememberUpdatedState(action)
    if (action == null) {
        return this
    }
    return pointerInput(axis) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            if (isTaken(down.position)) {
                return@awaitEachGesture
            }
            awaitSwipe(down, axis)?.let { swipe ->
                latest?.invoke(swipe)
                consumeRest()
            }
        }
    }
}

/** Follows the finger until it has swiped. Returns null if it does something else or a second one comes. */
suspend fun AwaitPointerEventScope.awaitSwipe(
    down: PointerInputChange,
    axis: SwipeAxis = SwipeAxis.SIDEWAYS,
): Swipe? {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val finger = event.changes.singleOrNull()?.takeIf { it.id == down.id && it.pressed } ?: return null
        when (val movement = axis.movement(finger.position - down.position, SwipeDistance.toPx())) {
            null -> Unit
            Movement.Other -> return null
            is Movement.Along -> {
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

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics

/** The second tap of an unsteady hand would hit a button that has just appeared. */
const val GUARD_MILLIS = 450L

/** What the touches on one open page have done so far. */
@Stable
class PageTouches(startsWithMenu: Boolean, private val clock: () -> Long = SystemClock::uptimeMillis) {
    private var usableFrom = clock() + GUARD_MILLIS

    var count by mutableIntStateOf(0)
        private set

    /** Whether the page shows its buttons. */
    var hasMenu by mutableStateOf(startsWithMenu)
        private set

    /** Returns whether the touch goes on to the buttons. The first one on a picture only brings them up. */
    fun onTouch(): Boolean {
        val now = clock()
        if (hasMenu && now < usableFrom) {
            return false
        }
        count++
        if (hasMenu) {
            return true
        }
        hasMenu = true
        usableFrom = now + GUARD_MILLIS
        return false
    }

    /** Makes the page a picture again; the next touch brings the buttons back. */
    fun hideMenu() {
        hasMenu = false
    }
}

/** Lets only those touches through to the page that [touches] accepts, and none while it closes. */
fun Modifier.pageTouches(touches: PageTouches, isOpen: Boolean, onTouch: () -> Unit): Modifier {
    fun accept(): Boolean {
        val isForButtons = isOpen && touches.onTouch()
        if (isOpen) {
            onTouch()
        }
        return isForButtons
    }
    // A screen reader sends no touches but asks for the action
    val forReaders = if (touches.hasMenu) Modifier else Modifier.semantics { onClick { !accept() } }
    return then(forReaders).pointerInput(touches, isOpen) {
        awaitEachGesture {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (!accept()) {
                event.changes.forEach { it.consume() }
            }
        }
    }
}

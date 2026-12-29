// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.link.DisplayMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** The running slideshow, as far as clients can control it. */
interface DisplayTarget {
    fun showPhoto(photo: Photo)

    /** Returns false if the frame has nothing to show on this page. */
    suspend fun showPage(page: Interlude): Boolean

    /** A note has arrived. Pages that have come by themselves make way for it. */
    fun onNote()

    /** Shows a note once more. Returns false if the frame does not have it. */
    fun showNote(key: String): Boolean
}

/** Connects the clients with whatever is on display. All members belong to the main thread. */
class RemoteDisplay {
    /** Null while the settings or the setup cover the slideshow. */
    var target: DisplayTarget? = null
        private set

    @Volatile
    var isAwake: Boolean = true
        private set

    private val isVisible = MutableStateFlow(false)
    private val isDark = MutableStateFlow(false)

    /** What the clients learn about the display. */
    val mode: Flow<DisplayMode> = combine(isVisible, isDark) { visible, dark ->
        when {
            !visible -> DisplayMode.OFF
            dark -> DisplayMode.DARK
            else -> DisplayMode.ON
        }
    }.distinctUntilChanged()

    private val mutableWakes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits whenever a client wants the dark frame to go on for a while. */
    val wakes: SharedFlow<Unit> = mutableWakes.asSharedFlow()

    fun onOpened(opened: DisplayTarget) {
        target = opened
    }

    fun onClosed(closed: DisplayTarget) {
        if (target === closed) {
            target = null
        }
    }

    fun onAwakeChanged(value: Boolean) {
        isAwake = value
    }

    /** Whether the window of the frame is on display at all. */
    fun onVisibleChanged(value: Boolean) {
        isVisible.value = value
    }

    fun onDarkChanged(value: Boolean) {
        isDark.value = value
    }

    fun wake() {
        if (!isAwake) {
            mutableWakes.tryEmit(Unit)
        }
    }
}

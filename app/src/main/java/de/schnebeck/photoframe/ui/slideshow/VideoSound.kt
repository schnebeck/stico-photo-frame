// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The sound of a video, which only a hand can switch on. It belongs to this one video and is gone with
 * it. Everything that takes the video from the display ends it as well: a page, the night, another photo.
 */
class VideoSound {
    private val mutableSlide = MutableStateFlow<String?>(null)
    private val ends = MutableSharedFlow<String>(extraBufferCapacity = 1)

    /** Slide whose video can be heard; null while everything is quiet. */
    val slide: StateFlow<String?> = mutableSlide.asStateFlow()

    fun start(slideId: String) {
        mutableSlide.value = slideId
    }

    fun stop() {
        mutableSlide.value = null
    }

    /** To be called when the video has reached its end. */
    fun onEnded(slideId: String) {
        ends.tryEmit(slideId)
    }

    suspend fun awaitEnd(slideId: String) {
        ends.first { it == slideId }
    }

    /** [shownId] is the slide on display, [isInSight] tells whether nothing covers it. */
    fun follow(scope: CoroutineScope, shownId: Flow<String?>, isInSight: List<Flow<Boolean>>) {
        scope.launch { shownId.collect { if (it != slide.value) stop() } }
        isInSight.forEach { sight -> scope.launch { sight.collect { if (!it) stop() } } }
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.day

import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.info.QuotePace
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One moment of the scene with the quote of the day on the picture of the day. */
data class DayScene(
    val quote: Quote?,
    val words: List<String>,
    /** Null if there is no picture; the quote then stands on the current photo. */
    val picture: LoadedDayPicture?,
    /** Position of the word that stands out; before the first word it is -1. */
    val activeWord: Int = BEFORE_FIRST_WORD,
    /** Whether the words are visible; without them the picture is shown in full brightness. */
    val showsQuote: Boolean = quote != null,
) {
    val isRead: Boolean
        get() = activeWord >= words.size

    companion object {
        const val BEFORE_FIRST_WORD = -1
    }
}

/**
 * Runs the scene: the quote appears, one word after the other stands out, the quote rests, fades
 * away and leaves the view on the picture.
 */
class DayScenePlayer(
    private val restTime: Duration = REST_TIME,
    private val pictureTime: Duration = PICTURE_TIME,
) {
    private val mutableScene = MutableStateFlow<DayScene?>(null)
    val scene: StateFlow<DayScene?> = mutableScene.asStateFlow()

    /**
     * Returns when the scene is over, not before the time [minimum]; its last part gets longer for
     * that. A cancelled scene disappears at once.
     */
    suspend fun play(quote: Quote?, picture: LoadedDayPicture?, minimum: Duration = Duration.ZERO) {
        if (quote == null && picture == null) {
            return
        }
        val words = quote?.let { QuotePace.words(it.text) }.orEmpty()
        var left = minimum - APPEAR_TIME
        try {
            mutableScene.value = DayScene(quote, words, picture)
            delay(APPEAR_TIME)
            if (quote != null) {
                left -= read(words) + FADE_TIME
                val rest = if (picture == null) maxOf(restTime, left) else restTime
                delay(rest)
                left -= rest
                mutableScene.update { it?.copy(showsQuote = false) }
                delay(FADE_TIME)
            }
            if (picture != null) {
                delay(maxOf(pictureTime, left))
            }
        } finally {
            mutableScene.value = null
        }
    }

    /** Returns the time the words have taken. */
    private suspend fun read(words: List<String>): Duration {
        var time = Duration.ZERO
        words.forEachIndexed { index, word ->
            val duration = QuotePace.durationOf(word)
            mutableScene.update { it?.copy(activeWord = index) }
            delay(duration)
            time += duration
        }
        mutableScene.update { it?.copy(activeWord = words.size) }
        return time
    }

    companion object {
        val APPEAR_TIME = 2.seconds
        val REST_TIME = 6.seconds
        val FADE_TIME = 1.5.seconds
        val PICTURE_TIME = 10.seconds
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Splits a quote into words and gives each of them the time it takes to read it calmly. */
object QuotePace {
    private val BASE = 240.milliseconds
    private val PER_CHARACTER = 45.milliseconds
    private val PAUSE_IN_SENTENCE = 200.milliseconds
    private val PAUSE_AFTER_SENTENCE = 450.milliseconds
    private const val SENTENCE_ENDS = ".!?\u2026"
    private const val CLAUSE_ENDS = ",;:\u2013\u2014-"
    private const val CLOSING_MARKS = "\"')]\u201C\u201D\u2018\u2019\u00AB\u00BB"

    /** A dash standing alone belongs to the word before it. */
    fun words(text: String): List<String> {
        val words = mutableListOf<String>()
        text.split(' ').filter { it.isNotEmpty() }.forEach { part ->
            if (words.isNotEmpty() && part.none { it.isLetterOrDigit() }) {
                words[words.lastIndex] += " $part"
            } else {
                words += part
            }
        }
        return words
    }

    fun durationOf(word: String): Duration {
        val pause = when (word.trimEnd { it in CLOSING_MARKS }.lastOrNull()) {
            null -> Duration.ZERO
            in SENTENCE_ENDS -> PAUSE_AFTER_SENTENCE
            in CLAUSE_ENDS -> PAUSE_IN_SENTENCE
            else -> Duration.ZERO
        }
        return BASE + PER_CHARACTER * word.length + pause
    }
}

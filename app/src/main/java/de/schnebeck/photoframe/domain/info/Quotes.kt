// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.LocalDate

data class Quote(
    val text: String,
    /** Person or work the quote comes from, if known. */
    val origin: String? = null,
)

object Quotes {
    private const val MAX_QUOTES = 5_000
    const val MAX_QUOTE_LENGTH = 280

    /** One quote per line; the text is untrusted and is reduced to plain single lines. */
    fun parse(text: String): List<Quote> = text.lineSequence()
        .take(MAX_QUOTES)
        .map { TextSanitizer.singleLine(it, MAX_QUOTE_LENGTH) }
        .filter { it.isNotEmpty() }
        .distinct()
        .map { Quote(it) }
        .toList()

    /** The same quote all day; every quote has its turn before one comes again. */
    fun ofDay(quotes: List<Quote>, date: LocalDate): Quote? {
        if (quotes.isEmpty()) {
            return null
        }
        return quotes[Math.floorMod(date.toEpochDay(), quotes.size.toLong()).toInt()]
    }
}

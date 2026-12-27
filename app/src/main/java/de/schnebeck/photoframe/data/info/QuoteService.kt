// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.info.Quotes
import de.schnebeck.photoframe.domain.info.TextSanitizer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Random quotes of the free service zitat-service.de, whose collection is available under the
 * licence CC BY 4.0. The service knows no quote of the day, so the frame keeps one for a day.
 */
object QuoteService {
    private const val ENDPOINT = "https://api.zitat-service.de/v1/quote?language="
    private const val FALLBACK_LANGUAGE = "en"
    private const val MAX_ORIGIN_LENGTH = 80
    private const val UNKNOWN_AUTHOR = 0
    private const val MAX_ATTEMPTS = 3
    private val languages = setOf("de", FALLBACK_LANGUAGE, "es", "ja", "uk")
    private val json = Json { ignoreUnknownKeys = true }

    fun urlFor(language: String): String =
        ENDPOINT + (language.takeIf { it in languages } ?: FALLBACK_LANGUAGE)

    /** Asks again if a quote is too long to be shown in full. */
    suspend fun load(fetcher: SourceFetcher, language: String): String {
        var answer = ""
        repeat(MAX_ATTEMPTS) {
            answer = fetcher.fetchText(urlFor(language), credentials = null)
            if (decode(answer).quote.length <= Quotes.MAX_QUOTE_LENGTH) {
                return answer
            }
        }
        return answer
    }

    fun parse(text: String): Quote {
        val answer = decode(text)
        val quote = TextSanitizer.singleLine(answer.quote, Quotes.MAX_QUOTE_LENGTH)
        if (quote.isEmpty()) {
            throw MalformedResponseException("Empty quote")
        }
        // Without a known author, the source names the origin, for instance as a proverb
        val origin = if (answer.authorId == UNKNOWN_AUTHOR) answer.source else answer.authorName
        val cleanOrigin = origin?.let { TextSanitizer.singleLine(it, MAX_ORIGIN_LENGTH) }
        return Quote(quote, cleanOrigin?.takeIf { it.isNotEmpty() })
    }

    private fun decode(text: String): Answer = try {
        json.decodeFromString<Answer>(text)
    } catch (e: SerializationException) {
        throw MalformedResponseException("Unexpected quote answer: ${e.message}")
    }

    @Serializable
    private data class Answer(
        val quote: String,
        val source: String? = null,
        val authorId: Int = UNKNOWN_AUTHOR,
        val authorName: String? = null,
    )
}

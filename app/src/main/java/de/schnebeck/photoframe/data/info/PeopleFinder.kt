// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import android.util.Log
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.HeadlineNames
import java.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * Finds out whether headlines are about somebody from Germany or from abroad. The German Wikipedia
 * describes each person in a few words that begin with the nationality.
 */
class PeopleFinder(private val fetcher: SourceFetcher) {
    private val pause = ServicePause()

    /**
     * Those of [headlines] that are about people from abroad, or null if the encyclopedia does not
     * answer. One request answers for all of them.
     */
    suspend fun foreignOnes(headlines: List<String>): Set<String>? {
        val names = headlines.associateWith(HeadlineNames::candidates)
        val asked = names.values.flatten().distinct().take(MAX_TITLES)
        if (asked.isEmpty()) {
            return emptySet()
        }
        val descriptions = describe(asked) ?: return null
        return names.filterValues { isForeign(it, descriptions) }.keys
    }

    private suspend fun describe(names: List<String>): Map<String, String>? {
        if (!pause.isOver) {
            return null
        }
        return try {
            parse(fetcher.fetchText(urlFor(names), credentials = null))
        } catch (e: IOException) {
            Log.w(TAG, "No descriptions of people: ${e.message}")
            pause.beginAfter(e)
            null
        }
    }

    companion object {
        private const val TAG = "PeopleFinder"
        private const val ENDPOINT = "https://de.wikipedia.org/w/api.php"

        /** Limit of the service for one request. */
        private const val MAX_TITLES = 50
        private const val GERMAN = "deutsch"

        /** Pages that only list people or meanings of the same name. */
        private val listings = Regex("begriffskl|familienname|vorname|wikimedia", RegexOption.IGNORE_CASE)
        private val json = Json { ignoreUnknownKeys = true }

        fun urlFor(names: List<String>): String = ENDPOINT.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("format", "json")
            .addQueryParameter("formatversion", "2")
            .addQueryParameter("prop", "description")
            .addQueryParameter("redirects", "1")
            .addQueryParameter("titles", names.joinToString("|"))
            .build()
            .toString()

        /** Descriptions by the names that were asked for. */
        fun parse(text: String): Map<String, String> {
            val query = try {
                json.decodeFromString<Answer>(text).query
            } catch (e: SerializationException) {
                throw MalformedResponseException("Unexpected answer about people: ${e.message}")
            }
            val pages = query.pages.mapNotNull { page -> page.description?.let { page.title to it } }.toMap()
            val named = query.redirects.mapNotNull { rename -> pages[rename.to]?.let { rename.from to it } }
            return pages + named
        }

        /** The first name with a description decides. Whoever is unknown there is known only at home. */
        fun isForeign(names: List<String>, descriptions: Map<String, String>): Boolean {
            val description = names.firstNotNullOfOrNull { name ->
                descriptions[name]?.takeIf { !listings.containsMatchIn(it) }
            }
            return description != null && !description.contains(GERMAN, ignoreCase = true)
        }
    }

    @Serializable
    private data class Answer(val query: Query = Query())

    @Serializable
    private data class Query(val redirects: List<Rename> = emptyList(), val pages: List<Page> = emptyList())

    @Serializable
    private data class Rename(val from: String, val to: String)

    @Serializable
    private data class Page(val title: String, val description: String? = null)
}

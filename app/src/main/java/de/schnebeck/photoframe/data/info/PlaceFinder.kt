// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.TextSanitizer
import de.schnebeck.photoframe.domain.model.GeoPoint
import de.schnebeck.photoframe.domain.model.WeatherPlace
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl

/** Finds places by their name with the free search of Open-Meteo, based on GeoNames. */
class PlaceFinder(private val fetcher: SourceFetcher) {
    /** Matching places, the best one first; empty if there is none. */
    suspend fun find(name: String, language: String): List<WeatherPlace> =
        parse(fetcher.fetchText(urlFor(name, language), credentials = null))

    companion object {
        private const val ENDPOINT = "https://geocoding-api.open-meteo.com/v1/search"
        private const val MAX_RESULTS = 8
        private const val MAX_NAME_LENGTH = 80
        private val json = Json { ignoreUnknownKeys = true }

        fun urlFor(name: String, language: String): String = ENDPOINT.toHttpUrl().newBuilder()
            .addQueryParameter("name", name.trim())
            .addQueryParameter("count", MAX_RESULTS.toString())
            .addQueryParameter("language", language)
            .build()
            .toString()

        fun parse(text: String): List<WeatherPlace> {
            val answer = try {
                json.decodeFromString<Answer>(text)
            } catch (e: SerializationException) {
                throw MalformedResponseException("Unexpected place answer: ${e.message}")
            }
            return answer.results
                .map { WeatherPlace(clean(it.name), regionOf(it), GeoPoint(it.latitude, it.longitude)) }
                .filter { it.name.isNotEmpty() }
                .distinctBy { it.name to it.region }
        }

        /** Tells places of the same name apart, for instance "Lower Saxony, Germany". */
        private fun regionOf(match: Match): String =
            listOfNotNull(match.state, match.country).map(::clean).filter { it.isNotEmpty() }.joinToString(", ")

        private fun clean(text: String): String = TextSanitizer.singleLine(text, MAX_NAME_LENGTH)
    }

    @Serializable
    private data class Answer(val results: List<Match> = emptyList())

    @Serializable
    private data class Match(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        @SerialName("admin1") val state: String? = null,
        val country: String? = null,
    )
}

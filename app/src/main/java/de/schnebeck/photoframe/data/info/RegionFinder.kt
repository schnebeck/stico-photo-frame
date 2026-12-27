// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.TextSanitizer
import de.schnebeck.photoframe.domain.model.GeoPoint
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl

/** Country, states and town a position belongs to. */
data class Region(
    /** Two letters. */
    val country: String,
    /** Codes of ISO 3166-2, for instance "DE-BE". */
    val codes: Set<String>,
    val town: String?,
)

/** Finds the region of a position with Nominatim, the search of OpenStreetMap. */
class RegionFinder(private val fetcher: SourceFetcher) {
    suspend fun find(point: GeoPoint, language: String): Region =
        parse(fetcher.fetchText(urlFor(point, language), credentials = null))

    companion object {
        private const val ENDPOINT = "https://nominatim.openstreetmap.org/reverse"

        /** Detail of the answer: towns and municipalities, no streets. */
        private const val TOWN_LEVEL = 10
        private const val CODE_KEY = "ISO3166-2"
        private const val MAX_NAME_LENGTH = 60
        private val townKeys = listOf("city", "town", "village", "municipality")
        private val json = Json { ignoreUnknownKeys = true }

        /** Two decimals, about one kilometre, do not reveal the address. */
        fun urlFor(point: GeoPoint, language: String): String = ENDPOINT.toHttpUrl().newBuilder()
            .addQueryParameter("lat", String.format(Locale.ROOT, "%.2f", point.latitude))
            .addQueryParameter("lon", String.format(Locale.ROOT, "%.2f", point.longitude))
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("zoom", TOWN_LEVEL.toString())
            .addQueryParameter("accept-language", language)
            .build()
            .toString()

        fun parse(text: String): Region {
            val address = try {
                json.decodeFromString<Answer>(text).address
            } catch (e: SerializationException) {
                throw MalformedResponseException("Unexpected region answer: ${e.message}")
            }
            val country = address["country_code"] ?: throw MalformedResponseException("Position without a country")
            return Region(
                country = country.uppercase(),
                codes = address.filterKeys { it.startsWith(CODE_KEY) }.values.toSet(),
                town = townKeys.firstNotNullOfOrNull(address::get)
                    ?.let { TextSanitizer.singleLine(it, MAX_NAME_LENGTH) }
                    ?.takeIf { it.isNotEmpty() },
            )
        }
    }

    @Serializable
    private data class Answer(val address: Map<String, String> = emptyMap())
}

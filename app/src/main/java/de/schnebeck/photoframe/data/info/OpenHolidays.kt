// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.domain.info.Holiday
import de.schnebeck.photoframe.domain.info.TextSanitizer
import java.time.DateTimeException
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl

/** Address and answer format of the free OpenHolidays service. */
object OpenHolidays {
    private const val ENDPOINT = "https://openholidaysapi.org/PublicHolidays"
    private const val MAX_NAME_LENGTH = 60
    private val json = Json { ignoreUnknownKeys = true }

    fun urlFor(country: String, from: LocalDate, until: LocalDate, language: String): String =
        ENDPOINT.toHttpUrl().newBuilder()
            .addQueryParameter("countryIsoCode", country)
            .addQueryParameter("validFrom", from.toString())
            .addQueryParameter("validTo", until.toString())
            .addQueryParameter("languageIsoCode", language.uppercase())
            .build()
            .toString()

    /** Holidays of the whole country and those of the states or regions with one of [codes]. */
    fun parse(text: String, codes: Set<String>): List<Holiday> {
        val entries = try {
            json.decodeFromString<List<Entry>>(text)
        } catch (e: SerializationException) {
            throw MalformedResponseException("Unexpected holiday answer: ${e.message}")
        }
        return entries
            .filter { entry -> entry.nationwide || entry.subdivisions.any { it.code in codes } }
            .mapNotNull(::toHoliday)
            .distinct()
            .sortedBy { it.date }
    }

    private fun toHoliday(entry: Entry): Holiday? {
        val name = entry.name.firstOrNull()?.let { TextSanitizer.singleLine(it.text, MAX_NAME_LENGTH) }
        val date = try {
            LocalDate.parse(entry.startDate)
        } catch (_: DateTimeException) {
            return null
        }
        return if (name.isNullOrEmpty()) null else Holiday(date, name)
    }

    @Serializable
    private data class Entry(
        val startDate: String,
        val name: List<Name> = emptyList(),
        val nationwide: Boolean = false,
        val subdivisions: List<Subdivision> = emptyList(),
    )

    @Serializable
    private data class Name(val text: String)

    @Serializable
    private data class Subdivision(val code: String)
}

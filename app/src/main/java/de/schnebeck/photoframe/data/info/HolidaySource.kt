// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.Holiday
import de.schnebeck.photoframe.domain.model.GeoPoint
import de.schnebeck.photoframe.domain.model.WeatherPlace
import java.time.DateTimeException
import java.time.LocalDate
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Holidays of one region. */
data class LocalHolidays(
    /** Marks the region they were loaded for. */
    val key: String,
    /** Town at the position. */
    val town: String?,
    /** Codes of the region, see [Region.codes]. */
    val codes: Set<String>,
    val days: List<Holiday>,
)

/** Loads the public holidays that apply at the chosen place. */
class HolidaySource(
    private val fetcher: SourceFetcher,
    private val places: PlaceResolver,
    private val regions: RegionFinder,
) {
    /** Changes with the place and with the language, not with small movements of the device. */
    suspend fun keyOf(place: WeatherPlace, language: String): String =
        keyOf(places.pointOf(place, language), language)

    /** Returns what [parse] reads: the holidays of the year before [today]'s month, and of more than a year ahead. */
    suspend fun load(place: WeatherPlace, today: LocalDate, language: String): String {
        val point = places.pointOf(place, language)
        val region = regions.find(point, language)
        val month = today.withDayOfMonth(1)
        val from = month.minusMonths(MONTHS_BACK)
        val until = month.plusMonths(MONTHS)
        val answer = fetcher.fetchText(OpenHolidays.urlFor(region.country, from, until, language), credentials = null)
        val days = OpenHolidays.parse(answer, region.codes).map { StoredDay(it.date.toString(), it.name) }
        return Json.encodeToString(Stored(keyOf(point, language), region.town, region.codes, days))
    }

    fun parse(text: String): LocalHolidays = try {
        val stored = Json.decodeFromString<Stored>(text)
        val days = stored.days.map { Holiday(LocalDate.parse(it.date), it.name) }
        LocalHolidays(stored.key, stored.town, stored.codes, days)
    } catch (e: SerializationException) {
        throw MalformedResponseException("Unexpected stored holidays: ${e.message}")
    } catch (e: DateTimeException) {
        throw MalformedResponseException("Unexpected date of a holiday: ${e.message}")
    }

    /** One decimal, about ten kilometres. */
    private fun keyOf(point: GeoPoint, language: String): String =
        String.format(Locale.ROOT, "%.1f,%.1f,%s", point.latitude, point.longitude, language)

    @Serializable
    private data class Stored(
        val key: String,
        val town: String?,
        val codes: Set<String>,
        val days: List<StoredDay>,
    )

    @Serializable
    private data class StoredDay(val date: String, val name: String)

    private companion object {
        const val MONTHS = 14L

        /** As long as the calendar can show notes. */
        const val MONTHS_BACK = 12L
    }
}

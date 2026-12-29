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
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HolidaySourceTest {
    private val holidays = """[
        {"startDate":"2027-01-06","name":[{"language":"DE","text":"Epiphany"}],"nationwide":false,
         "subdivisions":[{"code":"DE-BW","shortName":"BW"},{"code":"DE-BY","shortName":"BY"}]},
        {"startDate":"2027-01-01","name":[{"language":"DE","text":"New Year"}],"nationwide":true},
        {"startDate":"2027-08-08","name":[{"language":"DE","text":"Peace"}],"nationwide":false,
         "subdivisions":[{"code":"DE-BY-AU","shortName":"AU"}]},
        {"startDate":"broken","name":[{"language":"DE","text":"No date"}],"nationwide":true},
        {"startDate":"2027-03-08","name":[],"nationwide":true}]"""
    private val region = """{"address":{"city":"Berlin","ISO3166-2-lvl4":"DE-BE","country_code":"de"}}"""

    @Test
    fun `holidays count for the country or for the state`() {
        val everywhere = OpenHolidays.parse(holidays, setOf("DE-BE"))
        assertEquals(listOf(Holiday(LocalDate.of(2027, 1, 1), "New Year")), everywhere)
        val bavaria = OpenHolidays.parse(holidays, setOf("DE-BY"))
        assertEquals(listOf("New Year", "Epiphany"), bavaria.map { it.name })
        assertThrows(MalformedResponseException::class.java) { OpenHolidays.parse("<html>", emptySet()) }
    }

    @Test
    fun `the request names country, period and language`() {
        val url = OpenHolidays.urlFor("DE", LocalDate.of(2026, 12, 1), LocalDate.of(2028, 2, 1), "de")
        assertTrue(url.contains("countryIsoCode=DE&validFrom=2026-12-01&validTo=2028-02-01&languageIsoCode=DE"))
    }

    @Test
    fun `the region has country, codes and town`() {
        assertEquals(Region("DE", setOf("DE-BE"), "Berlin"), RegionFinder.parse(region))
        assertThrows(MalformedResponseException::class.java) { RegionFinder.parse("""{"error":"Unable to geocode"}""") }
    }

    @Test
    fun `the region request does not contain the exact place`() {
        val url = RegionFinder.urlFor(GeoPoint(52.518611, -13.408056), "de")
        assertTrue(url.contains("lat=52.52&lon=-13.41"))
        assertFalse(url.contains("52.518"))
    }

    @Test
    fun `stored holidays know the region they belong to`() = runBlocking {
        val fetcher = mockk<SourceFetcher>()
        coEvery { fetcher.fetchText(match { "nominatim" in it }, null) } returns region
        coEvery { fetcher.fetchText(match { "openholidays" in it }, null) } returns holidays
        val places = PlaceResolver(mockk(), mockk()) { null }
        val source = HolidaySource(fetcher, places, RegionFinder(fetcher))
        val berlin = WeatherPlace("Berlin", point = GeoPoint(52.52, 13.41))
        val stored = source.parse(source.load(berlin, LocalDate.of(2026, 12, 27), "de"))
        assertEquals("Berlin", stored.town)
        assertEquals(setOf("DE-BE"), stored.codes)
        assertEquals(listOf("New Year"), stored.days.map { it.name })
        assertEquals(stored.key, source.keyOf(berlin, "de"))
        assertFalse(stored.key == source.keyOf(berlin.copy(point = GeoPoint(48.14, 11.58)), "de"))
        assertFalse(stored.key == source.keyOf(berlin, "en"))
        coVerify(exactly = 1) { fetcher.fetchText(match { "validFrom=2025-12-01&validTo=2028-02-01" in it }, null) }
        assertThrows(MalformedResponseException::class.java) { source.parse("{}") }
        Unit
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.model.GeoPoint
import de.schnebeck.photoframe.domain.model.WeatherPlace
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WebServicesTest {
    private fun quote(text: String, authorId: Int = 7) =
        """{"quote":"$text","language":"de","link":"https://a.example/1","source":"Proverb","authorId":$authorId,
            "authorName":"Some One"}"""

    @Test
    fun `a quote has its author, a proverb its source`() {
        assertEquals(Quote("Slow and steady.", "Some One"), QuoteService.parse(quote("Slow and\\nsteady.")))
        assertEquals(Quote("Early bird.", "Proverb"), QuoteService.parse(quote("Early bird.", authorId = 0)))
        assertNull(QuoteService.parse("""{"quote":"Alone","authorId":0,"authorName":"Unknown"}""").origin)
    }

    @Test
    fun `unusable quote answers are refused`() {
        val answers = listOf("""{"error":{"statusCode":400}}""", """{"quote":" "}""", "no json")
        answers.forEach { answer ->
            assertThrows(MalformedResponseException::class.java) { QuoteService.parse(answer) }
        }
    }

    @Test
    fun `languages without quotes get English ones`() {
        assertTrue(QuoteService.urlFor("de").endsWith("language=de"))
        assertTrue(QuoteService.urlFor("fr").endsWith("language=en"))
    }

    @Test
    fun `a quote that does not fit is replaced by another one, without the login`() = runBlocking {
        val fetcher = mockk<SourceFetcher>()
        coEvery { fetcher.fetchText(any(), null) } returnsMany listOf(quote("x".repeat(400)), quote("short"))
        assertEquals("short", QuoteService.parse(QuoteService.load(fetcher, "de")).text)
        coVerify(exactly = 2) { fetcher.fetchText(any(), null) }
    }

    @Test
    fun `places of the same name differ in their region`() {
        val answer = """{"results":[
            {"name":"Berlin","latitude":52.52,"longitude":13.41,"admin1":"Land Berlin","country":"Germany"},
            {"name":"Berlin","latitude":44.47,"longitude":-71.19,"admin1":"New Hampshire","country":"United States"},
            {"name":"Berlin","latitude":44.48,"longitude":-71.17,"admin1":"New Hampshire","country":"United States"},
            {"name":"Atlantis","latitude":0.0,"longitude":0.0}]}"""
        val places = PlaceFinder.parse(answer)
        assertEquals(listOf("Land Berlin, Germany", "New Hampshire, United States", ""), places.map { it.region })
        assertEquals(WeatherPlace("Berlin", "Land Berlin, Germany", GeoPoint(52.52, 13.41)), places.first())
        assertEquals(emptyList<WeatherPlace>(), PlaceFinder.parse("""{"generationtime_ms":0.05}"""))
    }

    @Test
    fun `the name of a place is encoded`() {
        val url = PlaceFinder.urlFor(" Bad K\u00f6nig & Co ", "de")
        assertTrue("name=Bad%20K%C3%B6nig%20%26%20Co&" in url, url)
    }

    @Test
    fun `the weather follows the device or the place`() = runBlocking {
        val fetcher = mockk<SourceFetcher>()
        val urls = mutableListOf<String>()
        coEvery { fetcher.fetchText(capture(urls), null) } returns "{}"
        val source = WeatherSource(fetcher, PlaceResolver(mockk(), mockk()) { GeoPoint(10.0, 20.0) })
        source.load(WeatherPlace("", point = GeoPoint(1.0, 2.0), isDevicePosition = true), "de")
        source.load(WeatherPlace("Town", point = GeoPoint(1.0, 2.0)), "de")
        assertTrue("latitude=10.00&longitude=20.00" in urls[0])
        assertTrue("latitude=1.00&longitude=2.00" in urls[1])
    }
}

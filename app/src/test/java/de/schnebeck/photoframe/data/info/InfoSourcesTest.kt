// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.PayloadTooLargeException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.DayPart
import de.schnebeck.photoframe.domain.info.PressureTrend
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.info.Quotes
import de.schnebeck.photoframe.domain.info.WeatherKind
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.GeoPoint
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class InfoSourcesTest {
    private val nextcloud = MockWebServer()
    private val stranger = MockWebServer()
    private val fetcher = SourceFetcher(OkHttpClient())
    private lateinit var credentials: FrameCredentials

    @BeforeEach
    fun start() {
        nextcloud.start()
        stranger.start()
        credentials = FrameCredentials(nextcloud.url("/").toString(), "frame", "secret")
    }

    @AfterEach
    fun stop() {
        nextcloud.close()
        stranger.close()
    }

    private fun fetch(source: String) = runBlocking { fetcher.fetchText(source, credentials) }

    @Test
    fun `the login goes to the Nextcloud only`() {
        nextcloud.enqueue(MockResponse(body = "a"))
        nextcloud.enqueue(MockResponse(body = "b"))
        stranger.enqueue(MockResponse(body = "c"))
        assertEquals("a", fetch("/Texts/quotes.txt"))
        assertEquals("b", fetch(nextcloud.url("/calendar?export").toString()))
        assertEquals("c", fetch(stranger.url("/quotes").toString()))
        val request = nextcloud.takeRequest()
        assertEquals("/remote.php/dav/files/frame/Texts/quotes.txt", request.url.encodedPath)
        assertNotNull(request.headers["Authorization"])
        assertNotNull(nextcloud.takeRequest().headers["Authorization"])
        assertNull(stranger.takeRequest().headers["Authorization"])
    }

    @Test
    fun `a redirect to another server does not take the login along`() {
        val target = stranger.url("/x").toString()
        nextcloud.enqueue(MockResponse(code = 302, headers = headersOf("Location", target)))
        stranger.enqueue(MockResponse(body = "x"))
        fetch("/quotes.txt")
        assertNull(stranger.takeRequest().headers["Authorization"])
    }

    @Test
    fun `unsuitable answers are refused`() {
        val htmlHeaders = headersOf("Content-Type", "text/html; charset=utf-8")
        nextcloud.enqueue(MockResponse(body = "<html>", headers = htmlHeaders))
        assertThrows(MalformedResponseException::class.java) { fetch("/a") }
        nextcloud.enqueue(MockResponse(body = "x".repeat(2 * 1024 * 1024 + 1)))
        assertThrows(PayloadTooLargeException::class.java) { fetch("/a") }
        nextcloud.enqueue(MockResponse(code = 404))
        assertThrows(HttpStatusException::class.java) { fetch("/a") }
    }

    @Test
    fun `quotes are plain single lines`() {
        val text = "\uFEFFFirst\r\n\r\n  Second\tline \n<b>Bold</b> stays text\u202E\nFirst\n\u0007\n"
        assertEquals(listOf("First", "Second line", "<b>Bold</b> stays text"), Quotes.parse(text).map { it.text })
        assertTrue(Quotes.parse("x".repeat(10_000)).single().text.length <= 281)
    }

    @Test
    fun `the quote changes daily and is the same all day`() {
        val quotes = listOf("a", "b", "c").map { Quote(it) }
        val start = LocalDate.of(2026, 12, 27)
        val week = List(6) { Quotes.ofDay(quotes, start.plusDays(it.toLong())) }
        assertEquals(quotes.toSet(), week.take(3).toSet())
        assertEquals(week.take(3), week.drop(3))
        assertNull(Quotes.ofDay(emptyList(), start))
        assertNotNull(Quotes.ofDay(quotes, LocalDate.of(1960, 1, 1)))
    }

    @Test
    fun `reads the weather answer`() {
        val text = """{"current":{"time":"2026-12-27T02:15","temperature_2m":8.9,"apparent_temperature":5.3,
            "relative_humidity_2m":86,"is_day":0,"weather_code":61,"pressure_msl":1012.7,"wind_speed_10m":14.8,
            "wind_direction_10m":227},"hourly":{"time":["2026-12-26T23:00","2026-12-27T00:00","2026-12-27T01:00",
            "2026-12-27T02:00","2026-12-27T03:00","2026-12-27T06:00"],"pressure_msl":[1014.4,1013.0],
            "temperature_2m":[9,9,9,8.5,7.5,null],"weather_code":[3,3,3,3,61,61],
            "precipitation_probability":[0,0,0,10,null,90]},
            "daily":{"time":["2026-12-27","2026-12-28","2026-12-29"],"weather_code":[61,80,null],
            "temperature_2m_max":[9.6,8.8,null],"temperature_2m_min":[5.6,4.0,3.0],
            "precipitation_probability_max":[30,null,10],"sunrise":["2026-12-27T08:16","2026-12-28T08:17",null],
            "sunset":["2026-12-27T15:57","2026-12-28T15:58",null]}}"""
        val now = Instant.parse("2026-12-27T01:20:00Z")
        val report = OpenMeteo.parse(text, now)
        assertEquals(8.9, report.temperature)
        assertEquals(5.6, report.minimum)
        assertEquals(WeatherKind.RAIN, report.kind)
        assertFalse(report.isDay)
        assertEquals(PressureTrend.FALLING, report.pressureTrend)
        assertEquals(LocalTime.of(15, 57), report.days.first().sunset)
        assertEquals(listOf(27, 28), report.days.map { it.date.dayOfMonth })
        assertNull(report.days.last().rainChance)
        // Only complete hours from the current one on make up the parts of the day
        val night = report.parts.single()
        assertEquals(DayPart.NIGHT, night.part)
        assertEquals(7.5, night.temperature)
        assertEquals(10.0, night.rainChance)
        assertTrue(report.isCurrent(now.plusSeconds(3_600)))
        assertFalse(report.isCurrent(now.plusSeconds(4 * 3_600)))
    }

    @Test
    fun `reads a weather answer with the main values only`() {
        val daily = """"daily":{"time":["2026-12-27"],"temperature_2m_max":[2],"temperature_2m_min":[1]}"""
        val current = """"current":{"temperature_2m":1.5,"weather_code":0}"""
        val now = Instant.parse("2026-12-27T01:20:00Z")
        val report = OpenMeteo.parse("{$current,$daily}", now)
        assertNull(report.pressureTrend)
        assertNull(report.humidity)
        val unusable = listOf(
            """{"error":true}""",
            """{$current,"daily":{"time":[],"temperature_2m_max":[],"temperature_2m_min":[]}}""",
            "{$current,${daily.replace("2026-12-27", "yesterday")}}",
        )
        unusable.forEach { answer ->
            assertThrows(MalformedResponseException::class.java) { OpenMeteo.parse(answer, now) }
        }
    }

    @Test
    fun `the weather request does not contain the exact place`() {
        val url = OpenMeteo.urlFor(GeoPoint(52.518611, -13.408056))
        assertTrue("latitude=52.52&longitude=-13.41&" in url)
    }
}

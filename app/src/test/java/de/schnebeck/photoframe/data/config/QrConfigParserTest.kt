// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.config

import de.schnebeck.photoframe.domain.config.ConfigError
import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.WeatherPlace
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class QrConfigParserTest {
    private val fullCode = """
        {
          "url": "https://cloud.example.com",
          "user": "frame_livingroom",
          "appPassword": "aaaaa-bbbbb-ccccc-ddddd-eeeee",
          "folders": ["/All_Frames", "Living Room/"],
          "weather": "Berlin",
          "birthdayIcsUrl": "https://cloud.example.com/remote.php/dav/calendars/x/contact_birthdays?export",
          "quotesPath": "/All_Frames/quotes.txt"
        }
    """.trimIndent()

    private fun valid(payload: String) = (QrConfigParser.parse(payload) as ConfigResult.Valid).config

    private fun error(payload: String) = (QrConfigParser.parse(payload) as ConfigResult.Invalid).error

    @Test
    fun `reads a complete code`() {
        val config = valid(fullCode)
        assertEquals("https://cloud.example.com", config.credentials.serverUrl)
        assertEquals("frame_livingroom", config.credentials.user)
        assertEquals(listOf("/All_Frames", "/Living Room"), config.sources.folders)
        assertEquals(WeatherPlace("Berlin"), config.sources.weatherPlace)
        assertEquals("/All_Frames/quotes.txt", config.sources.quotesSource)
    }

    @Test
    fun `optional sources may be missing`() {
        val config = valid("""{"url":"https://a.example","user":"u","appPassword":"p","folders":["/x"]}""")
        assertNull(config.sources.weatherPlace)
        assertNull(config.sources.birthdayIcsUrl)
        assertNull(config.sources.quotesSource)
    }

    @Test
    fun `a weather field that is not a name does not block the setup`() {
        listOf("""{"lat":52.4,"lon":9.7}""", "7", "null", "\"  \"").forEach { value ->
            val code = """{"url":"https://a.example","user":"u","appPassword":"p","folders":["/x"],"weather":$value}"""
            assertNull(valid(code).sources.weatherPlace)
        }
    }

    @Test
    fun `the password does not appear in the text form`() {
        assertFalse("aaaaa" in valid(fullCode).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "https://a.example/, https://a.example",
        "https://a.example/cloud/, https://a.example/cloud",
        "https://a.example/index.php/login, https://a.example",
        "https://a.example/cloud/apps/files?dir=/, https://a.example/cloud",
        "https://user:secret@a.example, https://a.example",
        "a.example, https://a.example",
    )
    fun `the server address is reduced to its base`(input: String, expected: String) {
        val config = valid("""{"url":"$input","user":"u","appPassword":"p","folders":["/x"]}""")
        assertEquals(expected, config.credentials.serverUrl)
    }

    @Test
    fun `other codes are refused`() {
        assertEquals(ConfigError.NOT_A_FRAME_CODE, error("https://example.com"))
        assertEquals(ConfigError.NOT_A_FRAME_CODE, error("""{"url":"https://a.example"}"""))
        assertEquals(ConfigError.NOT_A_FRAME_CODE, error("x".repeat(10_000)))
    }

    @Test
    fun `unsafe values are refused`() {
        fun code(url: String = "https://a.example", folder: String = "/x", extra: String = "") =
            """{"url":"$url","user":"u","appPassword":"p","folders":["$folder"]$extra}"""
        assertEquals(ConfigError.URL_NOT_HTTPS, error(code(url = "http://a.example")))
        assertEquals(ConfigError.URL_INVALID, error(code(url = "ftp://a.example")))
        assertEquals(ConfigError.FOLDER_INVALID, error(code(folder = "/x/../../other")))
        assertEquals(ConfigError.SOURCE_URL_INVALID, error(code(extra = ""","birthdayIcsUrl":"http://b.example"""")))
        assertEquals(ConfigError.SOURCE_URL_INVALID, error(code(extra = ""","quotesPath":"file:///etc/hosts"""")))
    }

    private fun login(payload: String) = QrConfigParser.parse(payload) as ConfigResult.WithoutFolders

    @Test
    fun `a code without folders keeps its other values`() {
        val code = """{"url":"https://a.example","user":"u","appPassword":"p","folders":[" "],"weather":"Berlin"}"""
        val config = login(code).config
        assertEquals("u", config.credentials.user)
        assertEquals(WeatherPlace("Berlin"), config.sources.weatherPlace)
        assertTrue(config.sources.folders.isEmpty())
    }

    @Test
    fun `reads the login code of an app password`() {
        val result = login("nc://login/user:frame&password:aaaaa-bbbbb&server:https://cloud.example.com/nextcloud")
        assertEquals(
            FrameCredentials("https://cloud.example.com/nextcloud", "frame", "aaaaa-bbbbb"),
            result.config.credentials,
        )
        assertFalse(result.isOneTime)
        assertFalse("aaaaa" in result.toString())
    }

    @Test
    fun `reads the login code of the account menu`() {
        val result = login("nc://onetime-login/user:frame&password:secret&server:https://cloud.example.com")
        assertTrue(result.isOneTime)
        assertEquals("secret", result.config.credentials.appPassword)
    }

    @ParameterizedTest
    @CsvSource(
        "anna+frame@example.com, anna+frame@example.com",
        "Anna Berg, Anna Berg",
        "anna%40a.example, anna@a.example",
    )
    fun `names in a login code may hold special characters`(written: String, expected: String) {
        val code = "nc://login/server:https://a.example&user:$written&password:p"
        assertEquals(expected, login(code).config.credentials.user)
    }

    @Test
    fun `incomplete login codes are refused`() {
        assertEquals(ConfigError.URL_NOT_HTTPS, error("nc://login/user:u&password:p&server:http://a.example"))
        assertEquals(ConfigError.URL_INVALID, error("nc://login/user:u&password:p"))
        assertEquals(ConfigError.PASSWORD_MISSING, error("nc://login/user:u&server:https://a.example"))
        assertEquals(ConfigError.NOT_A_FRAME_CODE, error("nc://open/user:u&password:p&server:https://a.example"))
    }
}

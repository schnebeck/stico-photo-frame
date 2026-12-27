// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class PictureServiceTest {
    @TempDir
    lateinit var directory: File
    private val fetcher = mockk<SourceFetcher>()
    private val service by lazy { PictureService(directory, fetcher) }
    private val today = LocalDate.of(2026, 12, 27)

    private fun answer(
        id: Int,
        address: String = "https://thumb.wikimedia.org/a.jpg",
        mime: String = "image/jpeg",
    ) = """
        {"query":{"pages":[{"pageid":$id,"imageinfo":[{"thumburl":"$address","mime":"$mime","extmetadata":{
          "Artist":{"value":"<a href=\"//x\" title=\"y\">Ann &amp; Bob</a>"},
          "LicenseShortName":{"value":"CC BY-SA 4.0"}}}]}]}}"""

    private fun prepare(text: String, description: String = """{"parse":{"text":"A <i>rare</i> bird"}}""") {
        coEvery { fetcher.fetchText(match { "action=query" in it }, null) } returns text
        coEvery { fetcher.fetchText(match { "action=parse" in it }, null) } returns description
        coEvery { fetcher.fetchFile(any(), any()) } answers { secondArg<File>().writeText("picture") }
    }

    @Test
    fun `loads the picture with its credits and removes the one before`() = runBlocking {
        prepare(answer(id = 1))
        val first = service.parse(service.load(today, "de"))!!
        assertEquals(listOf("Ann & Bob", "CC BY-SA 4.0", "Wikimedia Commons"), first.credits)
        assertEquals("A rare bird", first.title)
        val stored = service.load(today, "de")
        prepare(answer(id = 2))
        val second = service.parse(service.load(today.plusDays(1), "de"))!!
        assertTrue(second.file.exists())
        assertEquals(listOf(second.file.name), directory.list()!!.toList())
        assertNull(service.parse(stored))
    }

    @Test
    fun `asks for the day and does not load the same picture twice`() = runBlocking {
        prepare(answer(id = 1))
        repeat(2) { service.load(today, "de") }
        coVerify(exactly = 1) { fetcher.fetchFile("https://thumb.wikimedia.org/a.jpg", any()) }
        coVerify { fetcher.fetchText(match { "action=query" in it && "Potd%2F2026-12-27" in it }, null) }
        val description = CommonsApi.descriptionUrl(today, "de").toHttpUrl()
        val page = "Potd/2026-12-27 (de)"
        assertEquals("{{#ifexist:Template:$page|{{$page}}}}", description.queryParameter("text"))
        coVerify { fetcher.fetchText(description.toString(), null) }
    }

    @Test
    fun `without a description in the wanted language the picture has no title`() = runBlocking {
        prepare(answer(id = 1), description = """{"parse":{"text":""}}""")
        assertNull(service.parse(service.load(today, "de"))!!.title)
    }

    @Test
    fun `a refused description does not cost the picture`() = runBlocking {
        prepare(answer(id = 1))
        coEvery { fetcher.fetchText(match { "action=parse" in it }, null) } throws IOException("HTTP 429")
        val picture = service.parse(service.load(today, "de"))!!
        assertNull(picture.title)
        assertEquals(listOf("Ann & Bob", "CC BY-SA 4.0", "Wikimedia Commons"), picture.credits)
    }

    @Test
    fun `an unreadable stored answer is reported`() {
        assertThrows(MalformedResponseException::class.java) { service.parse(answer(id = 1)) }
    }

    @Test
    fun `foreign addresses and videos are refused`() {
        val answers = listOf(
            answer(1, address = "https://a.example/a.jpg"),
            answer(1, address = "http://thumb.wikimedia.org/a.jpg"),
            answer(1, address = "https://evilwikimedia.org/a.jpg"),
            answer(1, mime = "video/webm"),
            """{"batchcomplete":true}""",
            "too many requests",
        )
        answers.forEach { text ->
            prepare(text)
            assertThrows(MalformedResponseException::class.java) { runBlocking { service.load(today, "de") } }
        }
    }

    @Test
    fun `markup becomes text`() {
        assertEquals("a < b & \u00FC \u2013 &unknown;", HtmlText.plain("a &lt; b &amp; &#252; &#x2013; &unknown;", 80))
        assertEquals("text", HtmlText.plain("<style>.a{color:red}</style><b>text</b>", 80))
        assertEquals("&lt;", HtmlText.plain("&amp;lt;", 80))
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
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

    private fun bing(
        path: String = "/th?id=OHR.Snow_DE-DE1",
        text: String = "Snow (deep), Harz (\u00A9 Ann/Agency)",
        isBackground: Boolean = true,
    ) = """{"images":[{"urlbase":"$path","copyright":"$text","wp":$isBackground,"title":"Winter"}],"tooltips":{}}"""

    private fun picsum(id: String, width: Int = 5000, height: Int = 3333, author: String = "Ann Bob") =
        """[{"id":"$id","author":"$author","width":$width,"height":$height,"url":"https://a.example/x"}]"""

    private fun prepare(first: String, second: String = "[]") {
        coEvery { fetcher.fetchText(match { "bing.com" in it }, null) } returns first
        coEvery { fetcher.fetchText(match { "picsum.photos" in it }, null) } returns second
        coEvery { fetcher.fetchFile(any(), any()) } answers { secondArg<File>().writeText("picture") }
    }

    @Test
    fun `loads the picture with its credits and removes the one before`() = runBlocking {
        prepare(bing())
        val stored = service.load(today, "de")
        val first = service.parse(stored)!!
        assertEquals("Snow (deep), Harz", first.title)
        assertEquals(listOf("Ann/Agency", "Microsoft Bing"), first.credits)
        coVerify { fetcher.fetchText("https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=1&mkt=de-DE", null) }
        coVerify { fetcher.fetchFile("https://www.bing.com/th?id=OHR.Snow_DE-DE1_1920x1080.jpg", any()) }
        prepare(bing(path = "/th?id=OHR.Sea_DE-DE2"))
        val second = service.parse(service.load(today.plusDays(1), "de"))!!
        assertTrue(second.file.exists())
        assertEquals(listOf(second.file.name), directory.list()!!.toList())
        assertNull(service.parse(stored))
    }

    @Test
    fun `does not load the same picture twice`() = runBlocking {
        prepare(bing())
        repeat(2) { service.load(today, "de") }
        coVerify(exactly = 1) { fetcher.fetchFile(any(), any()) }
    }

    @Test
    fun `the other service steps in for every kind of failure`() = runBlocking {
        val unusable = listOf(
            bing(isBackground = false),
            bing(path = "https://a.example/a.jpg"),
            bing(path = "/th?id=OHR./../a"),
            """{"images":[]}""",
            "too many requests",
        )
        unusable.forEach { answer ->
            prepare(answer, picsum("7"))
            val picture = service.parse(service.load(today, "de"))!!
            assertEquals(listOf("Ann Bob", "Unsplash"), picture.credits)
            assertNull(picture.title)
        }
        prepare(bing(), picsum("8"))
        coEvery { fetcher.fetchText(match { "bing.com" in it }, null) } throws HttpStatusException(403)
        assertTrue("picsum-8" in service.load(today, "de"))
        // A description without its picture is no help either
        prepare(bing(), picsum("9"))
        coEvery { fetcher.fetchFile(match { "bing.com" in it }, any()) } throws IOException("reset")
        assertTrue("picsum-9" in service.load(today, "de"))
    }

    @Test
    fun `a text without an owner is a title as a whole`() {
        assertEquals("Harz", BingApi.photo(bing(text = "Harz")).title)
        assertEquals(listOf("Microsoft Bing"), BingApi.photo(bing(text = "Harz")).credits)
        assertNull(BingApi.photo(bing(text = "(\u00A9 Ann)")).title)
        assertTrue(BingApi.entryUrl("fr").endsWith("mkt=en-US"))
    }

    @Test
    fun `every day has another photo until all had their turn`() {
        val count = 993
        val addresses = (0L until count).map { PicsumApi.entryUrl(today.plusDays(it)) }
        assertEquals(count, addresses.toSet().size)
        assertEquals(addresses.first(), PicsumApi.entryUrl(today.plusDays(count.toLong())))
        assertEquals("https://picsum.photos/v2/list?page=1&limit=1", PicsumApi.entryUrl(LocalDate.ofEpochDay(0)))
    }

    @Test
    fun `the photo keeps its format and is never enlarged`() {
        val sizes = mapOf(
            (5000 to 3333) to "1920/1279",
            (3000 to 4000) to "1440/1920",
            (1600 to 1200) to "1600/1200",
            (90000 to 10) to "1920/1",
        )
        sizes.forEach { (size, expected) ->
            val photo = PicsumApi.photo(picsum("7", size.first, size.second, author = " "))
            assertEquals("https://picsum.photos/id/7/$expected.jpg", photo.address)
            assertEquals(listOf("Unsplash"), photo.credits)
        }
    }

    @Test
    fun `unusable answers of both services are reported`() {
        assertThrows(MalformedResponseException::class.java) { service.parse(bing()) }
        val answers = listOf("[]", picsum("../../a"), picsum("-1"), picsum("1", width = 0), """{"id":"1"}""", "busy")
        answers.forEach { text ->
            prepare("busy", text)
            assertThrows(MalformedResponseException::class.java) { runBlocking { service.load(today, "de") } }
        }
    }
}

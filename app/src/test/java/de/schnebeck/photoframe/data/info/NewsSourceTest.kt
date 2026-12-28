// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.GermanState
import de.schnebeck.photoframe.domain.info.NewsReport
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.domain.info.NewsTopic
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.kxml2.io.KXmlParser

class NewsSourceTest {
    private val now = Instant.parse("2026-12-27T12:00:00Z")
    private val fetcher = mockk<SourceFetcher>()
    private val source = NewsSource(fetcher, FeedParser { KXmlParser() }, PeopleFinder(fetcher))
    private val descriptions = """{"query":{"redirects":[{"from":"Ann Lee","to":"Ann Lee Smith"}],"pages":[
        {"title":"Ann Lee Smith","description":"US-amerikanische Schauspielerin"},
        {"title":"Paul Muster","description":"deutscher Musiker"},{"title":"Eva Beispiel","missing":true},
        {"title":"Tom Wolke","description":"Wikimedia-Begriffskl\u00E4rungsseite"}]}}"""

    private fun feed(vararg items: Triple<String, String, Long>): String {
        val entries = items.joinToString("") { (title, path, hours) ->
            val time = now.minus(Duration.ofHours(hours)).atOffset(ZoneOffset.UTC)
            val date = DateTimeFormatter.RFC_1123_DATE_TIME.format(time)
            "<item><title>$title</title><link>https://a.example$path</link><pubDate>$date</pubDate></item>"
        }
        return "<rss><channel>$entries</channel></rss>"
    }

    private fun answer(part: String, text: String) {
        coEvery { fetcher.fetchText(match { part in it }, null) } returns text
    }

    private fun refuse(part: String, code: Int = 503) {
        coEvery { fetcher.fetchText(match { part in it }, null) } throws HttpStatusException(code)
    }

    @BeforeEach
    fun prepare() {
        answer(
            "/inland/index",
            feed(
                Triple("Quiz of the week", "/inland/quiz", 1),
                Triple("Will there be a new law?", "/inland/innenpolitik/question", 1),
                Triple("New law", "/inland/innenpolitik/law", 2),
                Triple("Storm in the north", "/inland/gesellschaft/storm", 1),
                Triple("Old law", "/inland/innenpolitik/old", 48),
                Triple("Budget", "/inland/innenpolitik/budget", 30),
                Triple("Third", "/inland/innenpolitik/third", 1),
            ),
        )
        answer("/ausland/index", feed(Triple("Summit", "/ausland/summit", 3), Triple("New law", "/ausland/law", 3)))
        answer(
            "spiegel.de",
            feed(
                Triple("Ann Lee: Back on stage", "/panorama/leute/1", 80),
                Triple("Paul Muster singt wieder", "/panorama/leute/2", 5),
                Triple("Eva Beispiel und Tom Wolke haben geheiratet", "/panorama/leute/3", 6),
            ),
        )
        answer("wikipedia.org", descriptions)
        answer(
            "/regional/niedersachsen/",
            feed(Triple("Match", "/sport/match", 1), Triple("Bridge closed", "/inland/regional/bridge", 1)),
        )
    }

    private fun NewsReport.texts(scope: NewsScope, topic: NewsTopic): List<String> =
        page(scope, now).firstOrNull { it.topic == topic }?.headlines.orEmpty().map { it.text }

    private suspend fun load(state: GermanState? = GermanState.NIEDERSACHSEN, previous: NewsReport? = null) =
        source.parse(source.load(state, previous, now), now)

    @Test
    fun `the first recent headlines of the editors appear by subject and place`() = runTest {
        val report = load()
        assertEquals(listOf("New law", "Budget"), report.texts(NewsScope.HOME, NewsTopic.POLITICS))
        // A headline that is already on the page about the country does not come twice
        assertEquals(listOf("Summit"), report.texts(NewsScope.WORLD, NewsTopic.POLITICS))
        assertEquals(listOf("Bridge closed"), report.texts(NewsScope.REGION, NewsTopic.REGIONAL))
        assertEquals(GermanState.NIEDERSACHSEN, report.state)
        val sources = report.groups.associate { it.topic to it.headlines.map { line -> line.source }.toSet() }
        assertEquals(setOf("spiegel.de"), sources[NewsTopic.PEOPLE])
        assertEquals(setOf("tagesschau.de"), sources[NewsTopic.REGIONAL])
    }

    @Test
    fun `the nationality of the people decides about their page`() = runTest {
        val report = load()
        assertEquals(listOf("Ann Lee: Back on stage"), report.texts(NewsScope.WORLD, NewsTopic.PEOPLE))
        val atHome = listOf("Paul Muster singt wieder", "Eva Beispiel und Tom Wolke haben geheiratet")
        assertEquals(atHome, report.texts(NewsScope.HOME, NewsTopic.PEOPLE))
        coVerify(exactly = 1) { fetcher.fetchText(match { "wikipedia" in it }, null) }
    }

    @Test
    fun `people have a page of their own while nobody knows their country`() = runTest {
        refuse("wikipedia.org", code = 403)
        val report = load()
        val order = listOf(NewsScope.REGION, NewsScope.HOME, NewsScope.WORLD, NewsScope.PEOPLE)
        assertEquals(order, report.scopes(now))
        val shown = report.texts(NewsScope.PEOPLE, NewsTopic.PEOPLE)
        val names = listOf("Ann Lee", "Paul Muster", "Eva Beispiel")
        assertEquals(names, names.zip(shown).filter { (name, title) -> title.startsWith(name) }.map { it.first })
        assertTrue(report.texts(NewsScope.HOME, NewsTopic.PEOPLE).isEmpty())
        // After a refusal the encyclopedia is left alone
        load(previous = report)
        coVerify(exactly = 1) { fetcher.fetchText(match { "wikipedia" in it }, null) }
    }

    @Test
    fun `a feed that does not answer keeps its headlines`() = runTest {
        val first = load()
        refuse("/ausland/index")
        refuse("spiegel.de")
        val second = load(previous = first)
        assertEquals(listOf("Summit"), second.texts(NewsScope.WORLD, NewsTopic.POLITICS))
        assertEquals(listOf("Ann Lee: Back on stage"), second.texts(NewsScope.WORLD, NewsTopic.PEOPLE))
        assertTrue(load(previous = null).texts(NewsScope.WORLD, NewsTopic.POLITICS).isEmpty())
    }

    @Test
    fun `a report is complete as soon as every feed has answered`() = runTest {
        assertTrue(source.isComplete(load()))
        answer("spiegel.de", feed())
        assertTrue(source.isComplete(load()))
        refuse("spiegel.de")
        assertFalse(source.isComplete(load()))
        assertFalse(source.isComplete(load(state = null)))
    }

    @Test
    fun `without any answer there is no new report`() = runTest {
        listOf("tagesschau.de", "spiegel.de").forEach(::refuse)
        val failure = runCatching { load(previous = null) }.exceptionOrNull()
        assertTrue(failure is IOException)
    }

    @Test
    fun `outside of Germany there is no region`() = runTest {
        val report = load(state = null)
        assertNull(report.state)
        assertEquals(listOf(NewsScope.HOME, NewsScope.WORLD), report.scopes(now))
        coVerify(exactly = 0) { fetcher.fetchText(match { "regional" in it }, null) }
    }

    @Test
    fun `headlines disappear when they are old`() = runTest {
        val report = load()
        assertEquals(listOf(NewsScope.REGION, NewsScope.HOME, NewsScope.WORLD), report.scopes(now))
        // The budget has grown too old meanwhile, the report as a whole has not
        val later = now.plus(Duration.ofHours(6))
        val politics = report.page(NewsScope.HOME, later).first { it.topic == NewsTopic.POLITICS }
        assertEquals(listOf("New law", "Budget"), politics.headlines.map { it.text })
        assertTrue(report.scopes(later.plusSeconds(1)).isEmpty())
        assertThrows(MalformedResponseException::class.java) { source.parse("{}", now) }
    }

    @Test
    fun `every state has an address and a code`() = runTest {
        coEvery { fetcher.fetchText(match { "/regional/" in it }, null) } returns feed()
        GermanState.entries.forEach { load(it) }
        val names = listOf("badenwuerttemberg", "mecklenburgvorpommern", "sachsenanhalt", "thueringen")
        names.forEach { name -> coVerify { fetcher.fetchText(match { "/regional/$name/index" in it }, null) } }
        assertEquals(GermanState.BAYERN, GermanState.of(setOf("DE-BY", "DE-BY-AU")))
        assertNull(GermanState.of(setOf("AT-9")))
    }
}

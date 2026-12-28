// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import android.util.Log
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.FeedItem
import de.schnebeck.photoframe.domain.info.GermanState
import de.schnebeck.photoframe.domain.info.Headline
import de.schnebeck.photoframe.domain.info.NewsGroup
import de.schnebeck.photoframe.domain.info.NewsPicker
import de.schnebeck.photoframe.domain.info.NewsReport
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.domain.info.NewsTopic
import java.io.IOException
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Collects headlines from the public feeds of two editorial offices: politics and regions from the
 * Tagesschau, people from DER SPIEGEL.
 */
class NewsSource(
    private val fetcher: SourceFetcher,
    private val feeds: FeedParser,
    private val people: PeopleFinder,
) {
    /**
     * Returns what [parse] reads. A feed that does not answer keeps its headlines of the [previous]
     * report; only if none answers, the report fails as a whole.
     */
    suspend fun load(state: GermanState?, previous: NewsReport?, now: Instant): String {
        val parts = partsFor(state, now)
        val results = coroutineScope { parts.map { async { it to attempt(it) } }.awaitAll() }
        val failures = results.mapNotNull { (_, result) -> result.exceptionOrNull() }
        if (failures.size == parts.size) {
            throw failures.first()
        }
        val groups = results.flatMap { (part, result) ->
            result.getOrNull() ?: previous?.takeIf { it.state == state }?.groups.orEmpty().filter(part::covers)
        }
        return Json.encodeToString(Stored(state, withoutRepetitions(groups)))
    }

    /** Whether every feed has contributed to the report, even if it had nothing recent. */
    fun isComplete(report: NewsReport): Boolean =
        partsFor(report.state, report.fetchedAt).all { part -> report.groups.any(part::covers) }

    fun parse(text: String, fetchedAt: Instant): NewsReport = try {
        val stored = Json.decodeFromString<Stored>(text)
        NewsReport(stored.groups, stored.state, fetchedAt)
    } catch (e: SerializationException) {
        throw MalformedResponseException("Unexpected stored news: ${e.message}")
    }

    private fun partsFor(state: GermanState?, now: Instant): List<Part> = listOfNotNull(
        Part(NewsTopic.POLITICS, NewsScope.HOME) { politics(NewsScope.HOME, "inland", now) },
        Part(NewsTopic.POLITICS, NewsScope.WORLD) { politics(NewsScope.WORLD, "ausland", now) },
        Part(NewsTopic.PEOPLE) { people(now) },
        state?.let { Part(NewsTopic.REGIONAL) { regional(it, now) } },
    )

    private suspend fun politics(scope: NewsScope, department: String, now: Instant): List<NewsGroup> {
        val items = NewsPicker.top(feed("$TAGESSCHAU/$department/$FEED"), NewsTopic.POLITICS, now, TOP) { item ->
            otherSubjects.none { it in item.link }
        }
        return listOf(NewsGroup(scope, NewsTopic.POLITICS, items.map { it.toHeadline(TAGESSCHAU_NAME) }))
    }

    /** One feed for all people; where they come from decides about the page. */
    private suspend fun people(now: Instant): List<NewsGroup> {
        val items = NewsPicker.top(feed(SPIEGEL_PEOPLE), NewsTopic.PEOPLE, now, MAX_PEOPLE)
        val foreign = people.foreignOnes(items.map { it.title })
            ?: return listOf(groupOf(NewsScope.PEOPLE, items.take(MAX_UNSORTED)))
        val (abroad, home) = items.partition { it.title in foreign }
        return listOf(NewsScope.HOME to home, NewsScope.WORLD to abroad).map { (scope, chosen) ->
            groupOf(scope, chosen.take(TOP))
        }
    }

    private fun groupOf(scope: NewsScope, people: List<FeedItem>) =
        NewsGroup(scope, NewsTopic.PEOPLE, people.map { it.toHeadline(SPIEGEL_NAME) })

    private suspend fun regional(state: GermanState, now: Instant): List<NewsGroup> {
        val name = state.name.lowercase(Locale.ROOT).replace("_", "")
        val path = "/inland/regional/"
        // The feed of a state also carries the sports of its teams
        val items = NewsPicker.top(
            feed("$TAGESSCHAU$path$name/$FEED"), NewsTopic.REGIONAL, now, MAX_REGIONAL,
        ) { path in it.link }
        return listOf(NewsGroup(NewsScope.REGION, NewsTopic.REGIONAL, items.map { it.toHeadline(TAGESSCHAU_NAME) }))
    }

    private suspend fun feed(url: String): List<FeedItem> = feeds.parse(fetcher.fetchText(url, credentials = null))

    private fun FeedItem.toHeadline(source: String) = Headline(title, publishedAt.epochSecond, source)

    /** A report can be news in several departments at once. */
    private fun withoutRepetitions(groups: List<NewsGroup>): List<NewsGroup> {
        val seen = mutableSetOf<String>()
        return groups.map { group -> group.copy(headlines = group.headlines.filter { seen.add(it.text) }) }
    }

    private suspend fun attempt(part: Part): Result<List<NewsGroup>> = try {
        Result.success(part.load())
    } catch (e: IOException) {
        Log.w(TAG, "No headlines about ${part.topic}: ${e.message}")
        Result.failure(e)
    }

    /** One feed and the groups it fills. */
    private class Part(
        val topic: NewsTopic,
        private val scope: NewsScope? = null,
        val load: suspend () -> List<NewsGroup>,
    ) {
        fun covers(group: NewsGroup): Boolean = group.topic == topic && (scope == null || group.scope == scope)
    }

    @Serializable
    private data class Stored(val state: GermanState? = null, val groups: List<NewsGroup>)

    private companion object {
        const val TAG = "NewsSource"
        const val TAGESSCHAU = "https://www.tagesschau.de"
        const val FEED = "index~rss2.xml"
        const val SPIEGEL_PEOPLE = "https://www.spiegel.de/panorama/leute/index.rss"
        const val TAGESSCHAU_NAME = "tagesschau.de"
        const val SPIEGEL_NAME = "spiegel.de"
        const val TOP = 2
        const val MAX_REGIONAL = 4

        /** Enough to find two of both kinds, and few enough for one question about all names. */
        const val MAX_PEOPLE = 12

        /** As many as the pages about the country and the world show together. */
        const val MAX_UNSORTED = 2 * TOP

        /** Departments whose reports are not about politics or have a page of their own. */
        val otherSubjects = listOf("/inland/gesellschaft/", "/inland/regional/")
    }
}

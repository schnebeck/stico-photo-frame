// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable

/** How far away something has happened. Each scope is a page of its own, and the nearest one comes first. */
enum class NewsScope(
    /** The title of the page names the only subject, so that the headlines need no heading. */
    val hasOneSubject: Boolean = false,
) {
    /** The federal state of the chosen place. */
    REGION(hasOneSubject = true),
    HOME,
    WORLD,

    /** People from anywhere, while nobody answers the question where they come from. */
    PEOPLE(hasOneSubject = true),
}

/** Subject of some headlines, and the age up to which they are news. */
enum class NewsTopic(val maxAge: Duration) {
    POLITICS(Duration.ofHours(36)),

    /** Reports about people come more rarely and stay interesting for longer. */
    PEOPLE(Duration.ofDays(4)),
    REGIONAL(Duration.ofHours(36)),
}

@Serializable
data class Headline(
    val text: String,
    /** Seconds since 1970. */
    val publishedAt: Long,
    /** Name of the publisher as it has to appear beside the headline. */
    val source: String,
)

@Serializable
data class NewsGroup(val scope: NewsScope, val topic: NewsTopic, val headlines: List<Headline>)

/** The most important headlines at the time [fetchedAt]. */
data class NewsReport(
    val groups: List<NewsGroup>,
    /** State the regional headlines belong to. */
    val state: GermanState?,
    val fetchedAt: Instant,
) {
    /** What there is to read in [scope]; empty if there is nothing recent. */
    fun page(scope: NewsScope, now: Instant): List<NewsGroup> =
        if (Duration.between(fetchedAt, now) > MAX_AGE) {
            emptyList()
        } else {
            groups.filter { it.scope == scope }.mapNotNull { it.recent(now) }
        }

    fun scopes(now: Instant): List<NewsScope> = NewsScope.entries.filter { page(it, now).isNotEmpty() }

    private fun NewsGroup.recent(now: Instant): NewsGroup? {
        val oldest = now.minus(topic.maxAge).epochSecond
        return copy(headlines = headlines.filter { it.publishedAt >= oldest }).takeIf { it.headlines.isNotEmpty() }
    }

    private companion object {
        /** A frame without network must not present the morning's headlines in the evening. */
        val MAX_AGE: Duration = Duration.ofHours(6)
    }
}

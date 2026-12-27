// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.Instant

/** An entry of a news feed. */
data class FeedItem(val title: String, val link: String, val publishedAt: Instant)

/** Chooses headlines from a feed. The feeds are in the order in which their editors rank the reports. */
object NewsPicker {
    /** Entries that advertise something or only make sense on a screen with links. */
    private val unwanted = Regex(
        "quiz|whatsapp|newsletter|podcast|liveblog|liveticker|live-ticker|gewinnspiel|anzeige:|teste dein",
        RegexOption.IGNORE_CASE,
    )

    /** The first [count] entries that are recent and [isWanted]. */
    fun top(
        items: List<FeedItem>,
        topic: NewsTopic,
        now: Instant,
        count: Int,
        isWanted: (FeedItem) -> Boolean = { true },
    ): List<FeedItem> {
        val oldest = now.minus(topic.maxAge)
        return items.asSequence()
            .filter { it.publishedAt >= oldest && isNews(it.title) && isWanted(it) }
            .distinctBy { it.title }
            .take(count)
            .toList()
    }

    /** A question only makes curious for a text that the frame does not show. */
    private fun isNews(title: String): Boolean = !title.endsWith('?') && !unwanted.containsMatchIn(title)
}

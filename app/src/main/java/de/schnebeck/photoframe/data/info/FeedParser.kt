// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.webdav.forEachChild
import de.schnebeck.photoframe.data.webdav.skipElement
import de.schnebeck.photoframe.domain.info.FeedItem
import java.io.StringReader
import java.time.DateTimeException
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

/** Reads the entries of an RSS feed. */
class FeedParser(private val newParser: () -> XmlPullParser) {
    fun parse(xml: String): List<FeedItem> = try {
        val parser = newParser()
        parser.setInput(StringReader(xml))
        read(parser)
    } catch (e: XmlPullParserException) {
        throw MalformedResponseException("The feed is not valid XML: ${e.message}")
    }

    private fun read(parser: XmlPullParser): List<FeedItem> {
        val items = mutableListOf<FeedItem>()
        while (items.size < MAX_ITEMS && parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "item") {
                readItem(parser)?.let(items::add)
            }
        }
        return items
    }

    /** Null for an entry without a headline or without a time. */
    private fun readItem(parser: XmlPullParser): FeedItem? {
        var title = ""
        var link = ""
        var published: Instant? = null
        parser.forEachChild {
            when (parser.name) {
                "title" -> title = HtmlText.plain(parser.nextText(), MAX_TITLE_LENGTH)
                "link" -> link = parser.nextText().trim()
                "pubDate" -> published = timeOf(parser.nextText())
                else -> parser.skipElement()
            }
        }
        return published?.takeIf { title.isNotEmpty() }?.let { FeedItem(title, link, it) }
    }

    private fun timeOf(text: String): Instant? = try {
        ZonedDateTime.parse(text.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
    } catch (_: DateTimeException) {
        null
    }

    private companion object {
        const val MAX_ITEMS = 100
        const val MAX_TITLE_LENGTH = 160
    }
}

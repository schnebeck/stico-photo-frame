// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.kxml2.io.KXmlParser

class FeedParserTest {
    private val parser = FeedParser { KXmlParser() }

    @Test
    fun `reads headline, address and time of each entry`() {
        val items = parser.parse(
            """<?xml version="1.0"?><rss version="2.0"><channel><title>Feed</title><link>https://a.example</link>
            <item><title><![CDATA[Law &amp; order: <b>new</b>  plan]]></title><link> https://a.example/1 </link>
            <description>Long</description><enclosure url="x"/><pubDate>Sun, 27 Dec 2026 12:00:00 +0100</pubDate></item>
            <item><title>No time</title><link>https://a.example/2</link></item>
            <item><title></title><pubDate>Sun, 27 Dec 2026 12:00:00 GMT</pubDate></item>
            <item><title>Second</title><pubDate>Sun, 27 Dec 2026 13:00:00 GMT</pubDate></item></channel></rss>""",
        )
        assertEquals(listOf("Law & order: new plan", "Second"), items.map { it.title })
        assertEquals("https://a.example/1", items.first().link)
        assertEquals(Instant.parse("2026-12-27T11:00:00Z"), items.first().publishedAt)
    }

    @Test
    fun `a broken feed is no feed`() {
        assertThrows(MalformedResponseException::class.java) { parser.parse("<rss><channel><item><title>x") }
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.domain.info.Birthday
import java.time.MonthDay
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IcsBirthdayParserTest {
    private val cake = "\uD83C\uDF82"

    /** Event in the form a Nextcloud 35 exports. */
    private fun event(summary: String, date: String, type: String? = "BDAY", year: String? = null) = listOfNotNull(
        "BEGIN:VEVENT",
        "DTSTAMP:20261227T012150Z",
        "DTSTART;VALUE=DATE:$date",
        "UID:21c09dd1",
        "RRULE:FREQ=YEARLY",
        "SUMMARY:$summary",
        "TRANSP:TRANSPARENT",
        type?.let { "X-NEXTCLOUD-BC-FIELD-TYPE:$it" },
        type?.let { "X-NEXTCLOUD-BC-UNKNOWN-YEAR:${if (year == null) 1 else 0}" },
        year?.let { "X-NEXTCLOUD-BC-YEAR:$it" },
        "BEGIN:VALARM",
        "ACTION:DISPLAY",
        "DTSTART:20000101",
        "SUMMARY:Alarm",
        "END:VALARM",
        "END:VEVENT",
    ).joinToString("\r\n", postfix = "\r\n")

    private fun calendar(vararg events: String) =
        "BEGIN:VCALENDAR\r\nVERSION:2.0\r\n" + events.joinToString("") + "END:VCALENDAR\r\n"

    private fun birthday(name: String, month: Int, day: Int, year: Int?) = Birthday(name, MonthDay.of(month, day), year)

    @Test
    fun `reads name, day and year`() {
        val ics = calendar(event("$cake J\u00F6rg M\u00FCller (1986)", "19861227", year = "1986"))
        assertEquals(listOf(birthday("J\u00F6rg M\u00FCller", 12, 27, 1986)), IcsBirthdayParser.parse(ics))
    }

    @Test
    fun `an unknown year stays unknown`() {
        assertNull(IcsBirthdayParser.parse(calendar(event("$cake No Year", "19700116"))).single().year)
    }

    @Test
    fun `days of death and anniversaries are no birthdays`() {
        val ics = calendar(
            event("Death of Someone (1999)", "19991228", type = "DEATHDATE", year = "1999"),
            event("\uD83D\uDC8D Someone (1970)", "19701229", type = "ANNIVERSARY", year = "1970"),
            event("$cake Someone Else (2001)", "20010406", year = "2001"),
        )
        assertEquals(listOf("Someone Else"), IcsBirthdayParser.parse(ics).map { it.name })
    }

    @Test
    fun `reads calendars of other sources`() {
        val ics = calendar(
            event("Anna (*1990)", "19900301T000000Z", type = null),
            event("Ben", "20200302", type = null),
        )
        assertEquals(
            listOf(birthday("Anna", 3, 1, 1990), birthday("Ben", 3, 2, null)),
            IcsBirthdayParser.parse(ics),
        )
    }

    @Test
    fun `joins folded lines and resolves escapes`() {
        val ics = calendar(event("Smith\\, Jo\r\n hn\\; Jr.", "19900301"))
        assertEquals("Smith, John; Jr.", IcsBirthdayParser.parse(ics).single().name)
    }

    @Test
    fun `damaged content is skipped`() {
        assertTrue(IcsBirthdayParser.parse("").isEmpty())
        assertTrue(IcsBirthdayParser.parse("END:VEVENT\nEND:VEVENT").isEmpty())
        assertTrue(IcsBirthdayParser.parse(calendar(event("X", "19901399"), event("$cake ", "19900101"))).isEmpty())
    }
}

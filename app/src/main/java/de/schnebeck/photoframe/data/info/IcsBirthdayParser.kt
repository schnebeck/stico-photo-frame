// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.domain.info.Birthday
import de.schnebeck.photoframe.domain.info.TextSanitizer
import java.time.DateTimeException
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter

/**
 * Reads birthdays from an iCalendar file. The birthday calendar of a Nextcloud also contains
 * anniversaries and days of death; its type field tells them apart. Calendars of other sources
 * have no such field, there every event counts.
 */
object IcsBirthdayParser {
    private const val MAX_BIRTHDAYS = 5_000
    private const val MAX_NAME_LENGTH = 80
    private const val DATE_LENGTH = 8
    private const val FIELD_TYPE = "X-NEXTCLOUD-BC-FIELD-TYPE"
    private const val FIELD_YEAR = "X-NEXTCLOUD-BC-YEAR"
    private const val FIELD_YEAR_UNKNOWN = "X-NEXTCLOUD-BC-UNKNOWN-YEAR"
    private const val TYPE_BIRTHDAY = "BDAY"
    private const val FLAG_SET = "1"

    /** Year of birth behind the name, written as (1970) or (*1970). */
    private val yearSuffix = Regex("""\s*\(\*?(\d{4})\)$""")

    /** Symbols such as a cake in front of the name. */
    private val symbolPrefix = Regex("""^[^\p{L}\p{N}]+""")
    private val foldedLine = Regex("\r?\n[ \t]")
    private val escapedCharacter = Regex("""\\([\\;,nN])""")

    fun parse(ics: String): List<Birthday> {
        val birthdays = LinkedHashSet<Birthday>()
        val openBlocks = ArrayDeque<String>()
        var event = mutableMapOf<String, String>()
        for (line in ics.replace(foldedLine, "").lineSequence()) {
            val value = line.substringAfter(':', "").trim()
            val name = line.substringBefore(':').substringBefore(';').trim().uppercase()
            when (name) {
                "BEGIN" -> {
                    openBlocks.addLast(value.uppercase())
                    if (openBlocks.last() == "VEVENT") {
                        event = mutableMapOf()
                    }
                }
                "END" -> {
                    if (openBlocks.removeLastOrNull() == "VEVENT") {
                        toBirthday(event)?.let(birthdays::add)
                    }
                }
                // Alarms inside an event have descriptions of their own
                else -> if (openBlocks.lastOrNull() == "VEVENT") {
                    event.putIfAbsent(name, value)
                }
            }
            if (birthdays.size >= MAX_BIRTHDAYS) {
                break
            }
        }
        return birthdays.toList()
    }

    private fun toBirthday(event: Map<String, String>): Birthday? {
        val type = event[FIELD_TYPE]
        val date = event["DTSTART"]?.let(::parseDate)
        val summary = event["SUMMARY"]?.let(::unescape)
        if (date == null || summary == null || (type != null && type != TYPE_BIRTHDAY)) {
            return null
        }
        val clean = TextSanitizer.singleLine(summary, MAX_NAME_LENGTH)
        val name = clean.replace(yearSuffix, "").replace(symbolPrefix, "").trim()
        if (name.isEmpty()) {
            return null
        }
        return Birthday(name, MonthDay.from(date), yearOf(event, clean))
    }

    private fun yearOf(event: Map<String, String>, summary: String): Int? {
        if (event[FIELD_YEAR_UNKNOWN] == FLAG_SET) {
            return null
        }
        return event[FIELD_YEAR]?.toIntOrNull()
            ?: yearSuffix.find(summary)?.groupValues?.get(1)?.toInt()
    }

    /** Takes the date part of both forms, 19700315 and 19700315T000000Z. */
    private fun parseDate(value: String): LocalDate? = try {
        LocalDate.parse(value.take(DATE_LENGTH), DateTimeFormatter.BASIC_ISO_DATE)
    } catch (_: DateTimeException) {
        null
    }

    private fun unescape(value: String): String = value.replace(escapedCharacter) { match ->
        val character = match.groupValues[1]
        if (character.equals("n", ignoreCase = true)) " " else character
    }
}

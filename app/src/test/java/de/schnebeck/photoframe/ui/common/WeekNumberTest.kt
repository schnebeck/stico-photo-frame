// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import java.time.LocalDate
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WeekNumberTest {
    private fun inGermany(date: String): Int = weekNumber(LocalDate.parse(date), Locale.GERMANY)

    @Test
    fun `the first days of a year can belong to the last week of the year before`() {
        assertEquals(53, inGermany("2026-12-31"))
        assertEquals(53, inGermany("2027-01-03"))
        assertEquals(1, inGermany("2027-01-04"))
    }

    @Test
    fun `the last days of a year can belong to the first week of the next one`() {
        assertEquals(52, inGermany("2025-12-28"))
        assertEquals(1, inGermany("2025-12-29"))
    }

    @Test
    fun `other regions count in their own way`() {
        assertEquals(1, weekNumber(LocalDate.parse("2027-01-01"), Locale.US))
        assertEquals(2, weekNumber(LocalDate.parse("2027-01-03"), Locale.US))
    }
}

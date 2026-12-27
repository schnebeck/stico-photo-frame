// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.LocalDate
import java.time.MonthDay

data class Birthday(
    val name: String,
    val day: MonthDay,
    /** Year of birth, if known. */
    val year: Int?,
) {
    /** Date of the birthday in [year]; February 29 is celebrated on February 28 in other years. */
    fun dateIn(year: Int): LocalDate = day.atYear(year)

    /** Age reached in [year], if the year of birth is known. */
    fun ageIn(year: Int): Int? = this.year?.let { year - it }?.takeIf { it > 0 }
}

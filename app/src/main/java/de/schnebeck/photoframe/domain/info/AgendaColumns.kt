// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.YearMonth

sealed interface AgendaRow {
    data class Heading(val month: YearMonth) : AgendaRow

    data class Item(val entry: AgendaEntry) : AgendaRow
}

/** Divides a list of months into columns of equal height. */
object AgendaColumns {
    /** Smallest height of a column: a heading with one entry. */
    const val MIN_ROWS = 2

    /**
     * A month that goes on in the next column gets its heading there again, and no heading stands
     * alone at the end of a column.
     */
    fun divide(months: List<AgendaMonth>, rowsPerColumn: Int): List<List<AgendaRow>> {
        require(rowsPerColumn >= MIN_ROWS) { "A column needs room for a heading and an entry" }
        val columns = mutableListOf(mutableListOf<AgendaRow>())
        months.forEach { month ->
            if (columns.last().size + MIN_ROWS > rowsPerColumn) {
                columns.add(mutableListOf())
            }
            columns.last().add(AgendaRow.Heading(month.month))
            month.entries.forEach { entry ->
                if (columns.last().size == rowsPerColumn) {
                    columns.add(mutableListOf(AgendaRow.Heading(month.month)))
                }
                columns.last().add(AgendaRow.Item(entry))
            }
        }
        return columns.filter { it.isNotEmpty() }
    }
}

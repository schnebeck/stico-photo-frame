// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.notes

/** Divides entries of different heights into sheets. */
object SheetDivider {
    /**
     * Returns the number of entries on each sheet. A sheet takes as many as fit into [limit], with
     * [gap] between them, and at least one.
     */
    fun divide(heights: List<Int>, gap: Int, limit: Int): List<Int> {
        val counts = mutableListOf<Int>()
        var used = 0
        for (height in heights) {
            val needed = used + gap + height
            if (counts.isNotEmpty() && needed <= limit) {
                counts[counts.lastIndex]++
                used = needed
            } else {
                counts += 1
                used = height
            }
        }
        return counts
    }
}

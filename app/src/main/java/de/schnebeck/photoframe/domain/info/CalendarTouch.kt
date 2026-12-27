// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import kotlin.math.hypot

/**
 * Days on a calendar are smaller than a fingertip. A touch therefore counts for the closest marked
 * day around it. Today is as easy to see as a marked day and always opens itself.
 */
object CalendarTouch {
    /** Reaches the eight neighbours of a day. */
    private const val REACH = 1.5

    /**
     * [day] was touched on a grid with [columns] days per line and [offset] empty places before the
     * first day. The result is [day] itself if it is [today] or if no day of [marked] is close.
     */
    fun target(day: Int, today: Int, marked: Set<Int>, columns: Int, offset: Int): Int {
        if (day == today) {
            return day
        }
        return marked
            .associateWith { distance(day - 1 + offset, it - 1 + offset, columns) }
            .filterValues { it <= REACH }
            .minByOrNull { it.value }
            ?.key
            ?: day
    }

    private fun distance(first: Int, second: Int, columns: Int): Double = hypot(
        (first / columns - second / columns).toDouble(),
        (first % columns - second % columns).toDouble(),
    )
}

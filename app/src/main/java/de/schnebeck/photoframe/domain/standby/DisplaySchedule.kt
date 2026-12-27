// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.standby

import java.time.LocalTime

/** Daily switch-on period in minutes since midnight; it may run past midnight. */
data class DisplaySchedule(
    val onMinute: Int,
    val offMinute: Int,
) {
    /** The switch-on minute belongs to the period, the switch-off minute does not. */
    fun isOn(time: LocalTime): Boolean {
        val minute = time.hour * MINUTES_PER_HOUR + time.minute
        return when {
            onMinute == offMinute -> true
            onMinute < offMinute -> minute in onMinute until offMinute
            else -> minute >= onMinute || minute < offMinute
        }
    }

    private companion object {
        const val MINUTES_PER_HOUR = 60
    }
}

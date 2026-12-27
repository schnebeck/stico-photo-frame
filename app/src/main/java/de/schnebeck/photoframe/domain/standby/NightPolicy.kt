// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.standby

import de.schnebeck.photoframe.domain.model.StandbySettings
import java.time.LocalDateTime
import java.time.LocalTime

/** Decides whether the display may go off completely. */
object NightPolicy {
    /**
     * End of the current night, or null if the display has to stay powered. A night clock needs it,
     * and so does a light sensor that is to notice the morning.
     */
    fun restEnd(settings: StandbySettings, usesLightSensor: Boolean, now: LocalDateTime): LocalDateTime? {
        val isDay = DisplaySchedule(settings.onMinute, settings.offMinute).isOn(now.toLocalTime())
        return if (isDay) null else nextMorning(settings, usesLightSensor, now)
    }

    /** The next time a display that may be off has to go on, also by day; null if it never goes off. */
    fun nextMorning(settings: StandbySettings, usesLightSensor: Boolean, now: LocalDateTime): LocalDateTime? {
        val isAllowed = settings.displayOff && settings.scheduleEnabled && !settings.nightClock && !usesLightSensor
        if (!isAllowed) {
            return null
        }
        val morning = now.toLocalDate().atTime(LocalTime.MIN.plusMinutes(settings.onMinute.toLong()))
        return if (morning > now) morning else morning.plusDays(1)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.standby

import de.schnebeck.photoframe.domain.model.StandbySettings
import java.time.LocalTime

/** Combines schedule, light and touch to the state of the display. */
object StandbyPolicy {
    /** Time the frame stays on after a touch in standby. */
    const val WAKE_MILLIS = 5L * 60L * 1_000L

    /** [light] is null without a light sensor or if its use is switched off. */
    fun isStandby(
        settings: StandbySettings,
        time: LocalTime,
        light: LightState?,
        wokenAtMillis: Long?,
        nowMillis: Long,
    ): Boolean {
        val isWoken = wokenAtMillis != null && nowMillis - wokenAtMillis < WAKE_MILLIS
        val isScheduledOff = settings.scheduleEnabled &&
            !DisplaySchedule(settings.onMinute, settings.offMinute).isOn(time)
        return !isWoken && (isScheduledOff || light == LightState.DARK)
    }

    /** The off time of the schedule; a frame without one counts with the usual times. */
    fun isNight(settings: StandbySettings, time: LocalTime): Boolean {
        val times = if (settings.scheduleEnabled) settings else StandbySettings()
        return !DisplaySchedule(times.onMinute, times.offMinute).isOn(time)
    }
}

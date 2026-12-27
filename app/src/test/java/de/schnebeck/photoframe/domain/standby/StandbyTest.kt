// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.standby

import de.schnebeck.photoframe.domain.model.StandbySettings
import java.time.LocalTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class StandbyTest {
    private fun minute(text: String) = LocalTime.parse(text).toSecondOfDay() / 60

    @ParameterizedTest
    @CsvSource(
        // Within one day
        "07:00, 22:30, 06:59, false",
        "07:00, 22:30, 07:00, true",
        "07:00, 22:30, 12:00, true",
        "07:00, 22:30, 22:29, true",
        "07:00, 22:30, 22:30, false",
        "07:00, 22:30, 00:00, false",
        // Past midnight
        "18:00, 01:30, 17:59, false",
        "18:00, 01:30, 18:00, true",
        "18:00, 01:30, 23:59, true",
        "18:00, 01:30, 00:00, true",
        "18:00, 01:30, 01:29, true",
        "18:00, 01:30, 01:30, false",
        // Until or from midnight
        "07:00, 00:00, 23:59, true",
        "07:00, 00:00, 00:00, false",
        "00:00, 06:00, 00:00, true",
        // Equal times mean the whole day
        "08:00, 08:00, 03:00, true",
    )
    fun `the schedule covers its period`(on: String, off: String, time: String, expected: Boolean) {
        assertEquals(expected, DisplaySchedule(minute(on), minute(off)).isOn(LocalTime.parse(time)))
    }

    @Test
    fun `schedule and light both lead to standby`() {
        val settings = StandbySettings(scheduleEnabled = true)
        val noon = LocalTime.NOON
        val night = LocalTime.of(23, 0)
        assertFalse(StandbyPolicy.isStandby(settings, noon, LightState.BRIGHT, null, 0))
        assertTrue(StandbyPolicy.isStandby(settings, noon, LightState.DARK, null, 0))
        assertTrue(StandbyPolicy.isStandby(settings, night, LightState.BRIGHT, null, 0))
        assertTrue(StandbyPolicy.isStandby(settings, night, null, null, 0))
        assertFalse(StandbyPolicy.isStandby(settings.copy(scheduleEnabled = false), night, null, null, 0))
    }

    @Test
    fun `a touch wakes the frame for a while`() {
        val settings = StandbySettings(scheduleEnabled = true)
        val night = LocalTime.of(23, 0)
        val end = 1_000 + StandbyPolicy.WAKE_MILLIS
        assertFalse(StandbyPolicy.isStandby(settings, night, LightState.DARK, 1_000, end - 1))
        assertTrue(StandbyPolicy.isStandby(settings, night, LightState.DARK, 1_000, end))
    }
}

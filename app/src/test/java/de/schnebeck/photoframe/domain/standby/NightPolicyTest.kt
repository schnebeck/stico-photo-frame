// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.standby

import de.schnebeck.photoframe.domain.model.StandbySettings
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NightPolicyTest {
    private val settings = StandbySettings(scheduleEnabled = true, displayOff = true)
    private val evening = LocalDateTime.of(2026, 3, 10, 23, 15)
    private val morning = LocalDateTime.of(2026, 3, 11, 7, 0)

    @Test
    fun `the rest ends with the schedule`() {
        assertEquals(morning, NightPolicy.restEnd(settings, usesLightSensor = false, evening))
        assertEquals(morning, NightPolicy.restEnd(settings, usesLightSensor = false, morning.minusMinutes(1)))
        assertNull(NightPolicy.restEnd(settings, usesLightSensor = false, morning))
    }

    @Test
    fun `the next morning is known by day as well`() {
        assertEquals(morning, NightPolicy.nextMorning(settings, usesLightSensor = false, evening))
        assertEquals(morning.plusDays(1), NightPolicy.nextMorning(settings, usesLightSensor = false, morning))
        assertNull(NightPolicy.nextMorning(settings.copy(displayOff = false), usesLightSensor = false, morning))
    }

    @Test
    fun `the display stays powered as long as something needs it`() {
        assertNull(NightPolicy.restEnd(settings.copy(nightClock = true), usesLightSensor = false, evening))
        assertNull(NightPolicy.restEnd(settings, usesLightSensor = true, evening))
        assertNull(NightPolicy.restEnd(settings.copy(scheduleEnabled = false), usesLightSensor = false, evening))
        assertNull(NightPolicy.restEnd(settings.copy(displayOff = false), usesLightSensor = false, evening))
    }

    @Test
    fun `a frame without a schedule counts with the usual night`() {
        val without = StandbySettings(scheduleEnabled = false, onMinute = 0, offMinute = 1)
        assertTrue(StandbyPolicy.isNight(without, LocalTime.of(22, 30)))
        assertTrue(StandbyPolicy.isNight(without, LocalTime.of(6, 59)))
        assertFalse(StandbyPolicy.isNight(without, LocalTime.of(7, 0)))
    }
}

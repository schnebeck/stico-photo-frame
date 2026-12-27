// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.standby

import de.schnebeck.photoframe.domain.model.LightSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LightStateMachineTest {
    private val settings = LightSettings(
        enabled = true,
        darkLux = 5,
        brightLux = 15,
        darkDelaySeconds = 60,
        brightDelaySeconds = 5,
    )
    private val machine = LightStateMachine(settings)

    private fun at(second: Int, lux: Float) = machine.update(lux, second * 1_000L)

    private fun darken() {
        at(0, 0f)
        assertEquals(LightState.DARK, at(60, 0f))
    }

    @Test
    fun `gets dark only after the whole delay`() {
        assertEquals(LightState.BRIGHT, at(0, 2f))
        assertEquals(LightState.BRIGHT, at(59, 2f))
        assertEquals(LightState.DARK, at(60, 2f))
    }

    @Test
    fun `a short shadow does not switch off`() {
        at(0, 2f)
        at(30, 40f)
        assertEquals(LightState.BRIGHT, at(61, 2f))
        assertEquals(LightState.BRIGHT, at(120, 2f))
        assertEquals(LightState.DARK, at(121, 2f))
    }

    @Test
    fun `gets bright after the short delay`() {
        darken()
        assertEquals(LightState.DARK, at(100, 80f))
        assertEquals(LightState.DARK, at(104, 80f))
        assertEquals(LightState.BRIGHT, at(105, 80f))
    }

    @Test
    fun `a passing light does not switch on`() {
        darken()
        at(100, 80f)
        at(103, 1f)
        assertEquals(LightState.DARK, at(106, 80f))
        assertEquals(LightState.DARK, at(110, 80f))
    }

    @Test
    fun `values between the thresholds keep either state`() {
        for (second in 0..600 step 10) {
            assertEquals(LightState.BRIGHT, at(second, 10f))
        }
        machine.update(0f, 700_000)
        machine.update(0f, 760_000)
        for (second in 800..1_400 step 10) {
            assertEquals(LightState.DARK, at(second, 10f))
        }
    }

    @Test
    fun `the thresholds themselves belong to the middle`() {
        at(0, 5f)
        assertEquals(LightState.BRIGHT, at(1_000, 5f))
        val dark = LightStateMachine(settings, LightState.DARK)
        dark.update(15f, 0)
        assertEquals(LightState.DARK, dark.update(15f, 1_000_000))
    }

    @Test
    fun `swapped thresholds do not make the state flicker`() {
        val withoutDelay = settings.copy(darkDelaySeconds = 0, brightDelaySeconds = 0)
        val swapped = LightStateMachine(withoutDelay.copy(darkLux = 20, brightLux = 10))
        assertEquals(LightState.DARK, swapped.update(15f, 0))
        assertEquals(LightState.DARK, swapped.update(15f, 1))
    }
}

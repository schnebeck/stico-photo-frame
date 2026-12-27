// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.standby

import de.schnebeck.photoframe.domain.model.LightSettings

enum class LightState {
    BRIGHT,
    DARK,
}

/**
 * Decides from the light sensor whether the room is dark. A change needs brightness beyond the
 * threshold of the other state for the whole delay; one reading in between starts the delay anew.
 * Readings between both thresholds never lead to a change.
 */
class LightStateMachine(
    private val settings: LightSettings,
    initial: LightState = LightState.BRIGHT,
) {
    var state: LightState = initial
        private set

    private var changeSinceMillis: Long? = null

    /**
     * Takes the latest reading. Has to be called repeatedly, because a sensor reports nothing while
     * the brightness stays the same. [nowMillis] comes from a clock that never runs backwards.
     */
    fun update(lux: Float, nowMillis: Long): LightState {
        if (!isBeyondThreshold(lux)) {
            changeSinceMillis = null
            return state
        }
        val since = changeSinceMillis ?: nowMillis.also { changeSinceMillis = it }
        if (nowMillis - since >= delayMillis()) {
            state = if (state == LightState.BRIGHT) LightState.DARK else LightState.BRIGHT
            changeSinceMillis = null
        }
        return state
    }

    private fun isBeyondThreshold(lux: Float): Boolean = when (state) {
        LightState.BRIGHT -> lux < settings.darkLux
        LightState.DARK -> lux > maxOf(settings.brightLux, settings.darkLux)
    }

    private fun delayMillis(): Long {
        val seconds = when (state) {
            LightState.BRIGHT -> settings.darkDelaySeconds
            LightState.DARK -> settings.brightDelaySeconds
        }
        return seconds * MILLIS_PER_SECOND
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.standby

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.data.link.RemoteDisplay
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.LightSettings
import de.schnebeck.photoframe.domain.standby.LightState
import de.schnebeck.photoframe.domain.standby.LightStateMachine
import de.schnebeck.photoframe.domain.standby.StandbyPolicy
import de.schnebeck.photoframe.system.LightSensor
import de.schnebeck.photoframe.system.NightRest
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StandbyState(
    val isStandby: Boolean = false,
    val showsClock: Boolean = false,
    /** End of the night in which the display may be off completely. */
    val restEnd: Instant? = null,
)

/** Decides every second whether the frame is on or in standby. */
class StandbyViewModel(
    settings: SettingsRepository,
    private val sensor: LightSensor,
    private val night: NightRest,
    private val display: RemoteDisplay,
) : ViewModel() {
    private val wokenAtMillis = MutableStateFlow<Long?>(null)

    private val ticks: Flow<Long> = flow {
        while (true) {
            emit(SystemClock.elapsedRealtime())
            delay(TICK)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val light: Flow<LightState?> = settings.settings
        .map { it.light }
        .distinctUntilChanged()
        .flatMapLatest { if (it.enabled && sensor.isAvailable) lightStates(it) else flowOf(null) }

    val state: StateFlow<StandbyState> =
        combine(settings.settings, light, wokenAtMillis, ticks) { current, lightState, wokenAt, now ->
            val isStandby = StandbyPolicy.isStandby(current.standby, LocalTime.now(), lightState, wokenAt, now)
            val restEnd = if (isStandby) night.endFor(current, LocalDateTime.now()) else null
            StandbyState(isStandby, current.standby.nightClock, restEnd)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(KEEP_ALIVE_MILLIS), StandbyState())

    init {
        viewModelScope.launch { display.wakes.collect { onWake() } }
    }

    /** Whoever switches the display on during the night wants to see the frame. */
    fun onStart() {
        if (night.until.value != null) {
            onWake()
            night.end()
        }
    }

    /**
     * Switches the display off after the clients have learned about it. Runs until it is cancelled
     * or somebody wakes the frame.
     */
    suspend fun rest(end: Instant?, allowOff: (Boolean) -> Unit) {
        if (end == null) {
            allowOff(false)
            night.end()
        } else {
            night.begin(end)
            delay(ANNOUNCEMENT_TIME)
            allowOff(true)
        }
    }

    /** A touch switches the frame on for a few minutes, for instance to reach the settings. */
    fun onWake() {
        wokenAtMillis.value = SystemClock.elapsedRealtime()
    }

    /** The clients shall know whether the frame shows something. */
    fun onDarkChanged(isDark: Boolean) = display.onDarkChanged(isDark)

    /** The sensor is silent while nothing changes, so the last reading is evaluated every second. */
    private fun lightStates(settings: LightSettings): Flow<LightState> {
        val machine = LightStateMachine(settings)
        return combine(sensor.readings.map<Float, Float?> { it }.onStart { emit(null) }, ticks) { lux, now ->
            if (lux == null) machine.state else machine.update(lux, now)
        }.distinctUntilChanged()
    }

    private companion object {
        val TICK = 1.seconds
        val ANNOUNCEMENT_TIME = 10.seconds
        const val KEEP_ALIVE_MILLIS = 5_000L
    }
}

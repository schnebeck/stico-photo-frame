// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.standby.NightPolicy
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Night with the display switched off. The device may sleep as deeply as the system wants; an alarm
 * brings the frame back in the morning. Nothing runs in between, so clients get no answers.
 *
 * The alarm belongs to the schedule and not to the state of the display: it waits for the next
 * morning by day as well, so that it is there however the display has gone off.
 */
class NightRest(
    private val context: Context,
    private val settings: SettingsRepository,
    private val lightSensor: LightSensor,
    private val starter: FrameStarter,
) {
    private val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutableUntil = MutableStateFlow<Instant?>(null)

    /** End of the running rest, null while the frame is on. */
    val until: StateFlow<Instant?> = mutableUntil.asStateFlow()

    /** A display that nobody switches on again must not go off. */
    val isPossible: Boolean
        get() = starter.isAllowed

    /** Keeps the alarm in step with the settings. */
    fun start() {
        scope.launch {
            settings.settings.map { it.standby to it.light }.distinctUntilChanged().collect { planMorning() }
        }
    }

    /** An alarm rings once, so the next one has to be set. */
    fun onMorning() {
        scope.launch { planMorning() }
    }

    /** End of the night in which the display may be off now, otherwise null. */
    fun endFor(current: FrameSettings, now: LocalDateTime): Instant? =
        NightPolicy.restEnd(current.standby, usesLightSensor(current), now)?.takeIf { isPossible }?.toInstant()

    /**
     * Begins the rest if the display is off at night, and returns whether that is the case. This also
     * covers the power key and a restart of the app.
     */
    suspend fun takesOver(): Boolean {
        val end = if (power.isInteractive) null else endFor(settings.currentSettings(), LocalDateTime.now())
        end?.let { begin(it) }
        return end != null
    }

    suspend fun begin(end: Instant) {
        mutableUntil.value = end
        planMorning()
    }

    fun end() {
        mutableUntil.value = null
    }

    private suspend fun planMorning() {
        val current = settings.currentSettings()
        val morning = NightPolicy.nextMorning(current.standby, usesLightSensor(current), LocalDateTime.now())
        if (morning == null || !isPossible) {
            alarms.cancel(morningCall())
            return
        }
        val millis = morning.toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, morningCall())
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, morningCall())
        }
    }

    private fun usesLightSensor(current: FrameSettings) = current.light.enabled && lightSensor.isAvailable

    private fun LocalDateTime.toInstant(): Instant = atZone(ZoneId.systemDefault()).toInstant()

    private fun morningCall(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, MorningReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

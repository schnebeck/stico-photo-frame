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
import java.time.Instant

/**
 * Rings in the morning. From Android 12 on, an exact alarm needs the consent of the user. Without it, two
 * inexact alarms share the work: one rings within ten minutes, but a device in deep sleep holds it back;
 * the other one reaches such a device as well, up to an hour late.
 */
class MorningAlarm(private val context: Context) {
    private val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    val isPunctual: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    fun set(time: Instant) {
        cancel()
        val millis = time.toEpochMilli()
        if (isPunctual) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, call(PROMPT))
        } else {
            alarms.setWindow(AlarmManager.RTC_WAKEUP, millis, WINDOW_MILLIS, call(PROMPT))
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, call(LATE))
        }
    }

    fun cancel() {
        alarms.cancel(call(PROMPT))
        alarms.cancel(call(LATE))
    }

    /** Alarms with different numbers do not replace each other. */
    private fun call(number: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        number,
        Intent(context, MorningReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val PROMPT = 0
        const val LATE = 1

        /** The shortest window that Android accepts. */
        const val WINDOW_MILLIS = 10 * 60_000L
    }
}

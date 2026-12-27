// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import de.schnebeck.photoframe.PhotoFrameApp

/** Ends the night of a frame whose display is off. */
class MorningReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        switchDisplayOn(context)
        val container = (context.applicationContext as PhotoFrameApp).container
        container.starter.open()
        container.night.onMorning()
    }

    /** The window of the frame asks for the same, but not every device follows a window in the background. */
    @Suppress("DEPRECATION")
    private fun switchDisplayOn(context: Context) {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val flags = PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP
        power.newWakeLock(flags, LOCK_NAME).acquire(START_TIME_MILLIS)
    }

    private companion object {
        const val LOCK_NAME = "PhotoFrame:morning"

        /** Until then the window of the frame keeps the display on. */
        const val START_TIME_MILLIS = 10_000L
    }
}

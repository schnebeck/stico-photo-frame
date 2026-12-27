// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.schnebeck.photoframe.PhotoFrameApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Opens the photo frame after the device has started, if autostart is on. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in bootActions) {
            return
        }
        val container = (context.applicationContext as PhotoFrameApp).container
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val settings = withTimeoutOrNull(SETTINGS_TIMEOUT_MILLIS) { container.settings.currentSettings() }
                if (settings?.autostart != false) {
                    container.starter.open()
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val SETTINGS_TIMEOUT_MILLIS = 5_000L
        val bootActions = setOf(Intent.ACTION_BOOT_COMPLETED, "android.intent.action.QUICKBOOT_POWERON")
    }
}

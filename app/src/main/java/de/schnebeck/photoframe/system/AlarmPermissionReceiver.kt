// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.schnebeck.photoframe.PhotoFrameApp

/** Sets the alarm of the morning again as soon as the user has allowed exact alarms. */
class AlarmPermissionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        (context.applicationContext as PhotoFrameApp).container.night.replan()
    }
}

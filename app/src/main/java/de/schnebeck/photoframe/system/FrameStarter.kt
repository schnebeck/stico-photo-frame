// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import de.schnebeck.photoframe.MainActivity

/** Opens the frame from the background: after booting, in the morning and when something covers it. */
class FrameStarter(private val context: Context, private val deviceLock: DeviceLock) {
    /** From Android 10 on, this needs the permission to draw over apps or the ownership of the device. */
    val isAllowed: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            Settings.canDrawOverlays(context) || deviceLock.isOwner

    fun open() {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        try {
            context.startActivity(intent)
        } catch (e: SecurityException) {
            Log.w(TAG, "The system refuses to open the frame", e)
        }
    }

    private companion object {
        const val TAG = "FrameStarter"
    }
}

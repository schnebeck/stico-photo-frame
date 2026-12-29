// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.annotation.RequiresApi

/** Roles and permissions a device needs to work as a permanent photo frame. */
class KioskController(
    private val context: Context,
    private val frontKeeper: FrontKeeper,
    private val deviceLock: DeviceLock,
    private val starter: FrameStarter,
    private val alarm: MorningAlarm,
) {
    private val homeActivity = ComponentName(context, "${context.packageName}.HomeActivity")

    /** Whether the app offers itself to the system as a home screen. */
    var isHomeOffered: Boolean
        get() = context.packageManager.getComponentEnabledSetting(homeActivity) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        set(value) {
            val state = if (value) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            context.packageManager.setComponentEnabledSetting(homeActivity, state, PackageManager.DONT_KILL_APP)
        }

    val needsStartPermission: Boolean
        get() = !starter.isAllowed

    val needsAlarmPermission: Boolean
        get() = !alarm.isPunctual

    val isDeviceOwner: Boolean
        get() = deviceLock.isOwner

    fun releaseDevice(activity: Activity) = deviceLock.release(activity)

    fun openHomeSettings(activity: Activity) = open(activity, Intent(Settings.ACTION_HOME_SETTINGS))

    fun openDeviceSettings(activity: Activity) = open(activity, Intent(Settings.ACTION_SETTINGS))

    fun openStartPermission(activity: Activity) =
        open(activity, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, ownPackage()))

    @RequiresApi(Build.VERSION_CODES.S)
    fun openAlarmPermission(activity: Activity) =
        open(activity, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, ownPackage()))

    private fun ownPackage(): Uri = Uri.fromParts("package", context.packageName, null)

    /** Devices with a reduced system may lack a settings page. */
    private fun open(activity: Activity, intent: Intent) {
        frontKeeper.pauseForSystemPage()
        deviceLock.unlock(activity)
        try {
            activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No settings page for ${intent.action}", e)
        }
    }

    private companion object {
        const val TAG = "KioskController"
    }
}

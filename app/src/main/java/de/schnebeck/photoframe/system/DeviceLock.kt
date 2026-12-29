// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import de.schnebeck.photoframe.MainActivity

/** Entry of the manifest that offers the frame as a home screen. Its name follows the code, not the id of the app. */
internal fun homeActivity(context: Context) =
    ComponentName(context, MainActivity::class.java.name.replaceAfterLast('.', "HomeActivity"))

/** Entry point the system needs to register the app as the owner of the device. */
class FrameAdminReceiver : DeviceAdminReceiver()

/**
 * Locks the device to the frame with the lock task mode of Android. That works without questions
 * only for the owner of the device; on any other device these functions have no effect.
 */
class DeviceLock(private val context: Context) {
    private val policy = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val admin = ComponentName(context, FrameAdminReceiver::class.java)
    private val homeActivity = homeActivity(context)

    val isOwner: Boolean
        get() = policy.isDeviceOwnerApp(context.packageName)

    fun lock(activity: Activity) {
        if (!isOwner || isLocked()) {
            return
        }
        policy.setLockTaskPackages(admin, arrayOf(context.packageName))
        policy.setKeyguardDisabled(admin, true)
        policy.addPersistentPreferredActivity(admin, homeFilter(), homeActivity)
        try {
            activity.startLockTask()
        } catch (e: IllegalArgumentException) {
            // Happens if the activity has lost the focus in the meantime; the next resume repeats it
            Log.w(TAG, "Lock task mode is not possible right now", e)
        }
    }

    /** Opens the way to other apps, for instance to the settings of the device. */
    fun unlock(activity: Activity) {
        if (isOwner && isLocked()) {
            activity.stopLockTask()
        }
    }

    /** Gives up the ownership; without this step the app of an owner cannot be uninstalled. */
    @Suppress("DEPRECATION")
    fun release(activity: Activity) {
        if (!isOwner) {
            return
        }
        unlock(activity)
        policy.setKeyguardDisabled(admin, false)
        policy.clearPackagePersistentPreferredActivities(admin, context.packageName)
        policy.clearDeviceOwnerApp(context.packageName)
    }

    private fun isLocked(): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return manager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    private fun homeFilter() = IntentFilter(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
        addCategory(Intent.CATEGORY_DEFAULT)
    }

    private companion object {
        const val TAG = "DeviceLock"
    }
}

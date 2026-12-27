// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Controls the window attributes of a frame: system bars, screen timeout and brightness. */
class WindowController(private val activity: Activity) {
    private val window = activity.window
    private val insetsController = WindowCompat.getInsetsController(window, window.decorView)

    fun hideSystemBars() {
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    }

    /**
     * Keeps the panel powered, in standby too, so that a tap can wake it. Otherwise the system
     * switches it off after the time set on the device.
     */
    fun setAlwaysOn(isOn: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (isOn) window.addFlags(flag) else window.clearFlags(flag)
    }

    /** Lets the frame appear at once after booting or after the power key. */
    @Suppress("DEPRECATION")
    fun showAboveLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            activity.setShowWhenLocked(true)
            activity.setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
            )
        }
    }

    /** Dims the panel to its minimum in standby and returns to the system brightness otherwise. */
    fun setStandby(isStandby: Boolean) {
        val attributes = window.attributes
        attributes.screenBrightness = if (isStandby) {
            STANDBY_BRIGHTNESS
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        window.attributes = attributes
    }

    private companion object {
        const val STANDBY_BRIGHTNESS = 0.01f
    }
}

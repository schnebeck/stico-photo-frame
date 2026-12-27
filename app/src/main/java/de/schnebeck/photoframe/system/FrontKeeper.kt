// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.os.SystemClock
import android.util.Log
import de.schnebeck.photoframe.data.settings.SettingsRepository
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Brings the frame back to the front when something else covers it: the home screen, another app
 * or a system page. Pages the user has opened from the settings of the frame may stay for a while.
 */
class FrontKeeper(
    private val settings: SettingsRepository,
    private val starter: FrameStarter,
    private val night: NightRest,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var returnJob: Job? = null
    private var pausedUntilMillis = 0L
    private var isVisible = false

    fun onVisible() {
        isVisible = true
        pausedUntilMillis = 0L
        returnJob?.cancel()
    }

    fun onHidden() {
        isVisible = false
        startReturning()
    }

    /** Gives the user time for a system page before the frame returns. */
    fun pauseForSystemPage() {
        pausedUntilMillis = SystemClock.elapsedRealtime() + SYSTEM_PAGE_TIME.inWholeMilliseconds
    }

    /** Safety net of the background work, in case the process was restarted while hidden. */
    fun ensureFront() {
        scope.launch {
            if (!isVisible && returnJob?.isActive != true) {
                startReturning()
            }
        }
    }

    /** The system may refuse a start, for instance shortly after the home key, so it is repeated. */
    private fun startReturning() {
        returnJob?.cancel()
        returnJob = scope.launch {
            if (night.takesOver()) {
                return@launch
            }
            delay((pausedUntilMillis - SystemClock.elapsedRealtime()).coerceAtLeast(0))
            repeat(MAX_ATTEMPTS) {
                delay(RETURN_DELAY)
                if (isVisible || night.takesOver() || !settings.currentSettings().keepInFront) {
                    return@launch
                }
                starter.open()
            }
            Log.w(TAG, "The system does not let the frame return to the front")
        }
    }

    private companion object {
        const val TAG = "FrontKeeper"
        const val MAX_ATTEMPTS = 20
        val RETURN_DELAY = 6.seconds
        val SYSTEM_PAGE_TIME = 10.minutes
    }
}

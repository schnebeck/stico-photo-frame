// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import de.schnebeck.photoframe.PhotoFrameApp

/** Background refresh of weather, birthdays and quotes; it also checks that the frame is visible. */
class InfoWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as PhotoFrameApp).container
        container.frontKeeper.ensureFront()
        val isComplete = container.info.refresh(isForced = inputData.getBoolean(KEY_FORCED, false))
        return when {
            isComplete -> Result.success()
            runAttemptCount < MAX_RETRIES -> Result.retry()
            else -> Result.failure()
        }
    }

    companion object {
        const val KEY_FORCED = "forced"
        private const val MAX_RETRIES = 5
    }
}

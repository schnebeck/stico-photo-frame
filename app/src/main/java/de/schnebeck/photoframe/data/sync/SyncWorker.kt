// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import de.schnebeck.photoframe.PhotoFrameApp

/** Background run of the photo sync. */
class SyncWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as PhotoFrameApp).container
        // Hearts of an earlier device decide which photos of a large archive stay
        container.marksBackup.update()
        val report = container.sync.run() ?: return Result.success()
        Log.i(TAG, "Sync finished: $report")
        return when {
            report.isSuccess -> Result.success()
            report.isWorthRetrying && runAttemptCount < MAX_RETRIES -> Result.retry()
            else -> Result.failure()
        }
    }

    private companion object {
        const val TAG = "SyncWorker"
        const val MAX_RETRIES = 5
    }
}

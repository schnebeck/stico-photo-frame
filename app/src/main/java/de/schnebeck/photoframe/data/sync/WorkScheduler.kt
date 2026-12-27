// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import de.schnebeck.photoframe.data.info.InfoWorker
import java.util.concurrent.TimeUnit

/**
 * Plans the background work. There is no network constraint: the system counts a Wi-Fi without
 * internet access as no network, although a Nextcloud at home is reachable there. A run without a
 * connection fails quickly and is repeated with growing delays.
 */
class WorkScheduler(context: Context) {
    private val workManager by lazy { WorkManager.getInstance(context) }

    fun schedule(syncIntervalMinutes: Int) {
        enqueuePeriodic<SyncWorker>(PERIODIC_SYNC, syncIntervalMinutes.toLong())
        enqueuePeriodic<InfoWorker>(PERIODIC_INFO, INFO_INTERVAL_MINUTES)
    }

    fun syncNow() {
        enqueueOnce<SyncWorker>(IMMEDIATE_SYNC)
    }

    /** Asks all information sources again, for instance after their addresses have changed. */
    fun refreshInfoNow() {
        enqueueOnce<InfoWorker>(IMMEDIATE_INFO, workDataOf(InfoWorker.KEY_FORCED to true))
    }

    fun cancelAll() {
        workNames.forEach(workManager::cancelUniqueWork)
    }

    private inline fun <reified W : CoroutineWorker> enqueuePeriodic(name: String, minutes: Long) {
        val request = PeriodicWorkRequestBuilder<W>(minutes, TimeUnit.MINUTES)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private inline fun <reified W : CoroutineWorker> enqueueOnce(name: String, input: Data = Data.EMPTY) {
        val request = OneTimeWorkRequestBuilder<W>()
            .setInputData(input)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
    }

    private companion object {
        const val PERIODIC_SYNC = "photo-sync"
        const val IMMEDIATE_SYNC = "photo-sync-now"
        const val PERIODIC_INFO = "info-refresh"
        const val IMMEDIATE_INFO = "info-refresh-now"
        const val INFO_INTERVAL_MINUTES = 30L
        const val BACKOFF_SECONDS = 30L
        val workNames = listOf(PERIODIC_SYNC, IMMEDIATE_SYNC, PERIODIC_INFO, IMMEDIATE_INFO)
    }
}

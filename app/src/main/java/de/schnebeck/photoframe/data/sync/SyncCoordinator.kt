// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.config.CredentialStore
import de.schnebeck.photoframe.data.link.ClientStore
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.VideoMode
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Runs one sync at a time for the stored account and publishes its status. */
class SyncCoordinator(
    private val credentials: CredentialStore,
    private val settings: SettingsRepository,
    private val syncer: PhotoSyncer,
    private val clients: ClientStore,
) {
    private val mutex = Mutex()
    private val mutableStatus = MutableStateFlow(SyncStatus())
    val status: StateFlow<SyncStatus> = mutableStatus.asStateFlow()

    /** Returns null if no account is set up. */
    suspend fun run(): SyncReport? = mutex.withLock {
        val account = credentials.current() ?: return null
        val folders = settings.currentSources().folders
        val clientFolders = clients.current().photoFolders.keys
        val withVideos = settings.currentSettings().slideshow.videos != VideoMode.OFF
        mutableStatus.update { it.copy(isRunning = true, progress = null) }
        var report: SyncReport? = null
        try {
            report = syncer.sync(account, folders + clientFolders, clientFolders, withVideos) { progress ->
                mutableStatus.update { it.copy(progress = progress) }
            }
            if (report.isSuccess) {
                settings.saveLastSync(Instant.now())
            }
            report
        } finally {
            mutableStatus.update { SyncStatus(lastReport = report ?: it.lastReport) }
        }
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.config

import de.schnebeck.photoframe.data.db.PhotoDatabase
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.info.InfoRepository
import de.schnebeck.photoframe.data.link.ClientAccess
import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.domain.model.FrameConfig
import de.schnebeck.photoframe.domain.model.FrameSources

/** Connects the frame with an account and disconnects it again. */
class AccountRepository(
    private val credentials: CredentialStore,
    private val settings: SettingsRepository,
    private val database: PhotoDatabase,
    private val scheduler: WorkScheduler,
    private val info: InfoRepository,
    private val files: PhotoFiles,
    private val marks: PhotoMarkStore,
    private val access: ClientAccess,
    private val notes: NoteRepository,
) {
    /** Stores a tested configuration. Photos of another account are removed first. */
    suspend fun activate(config: FrameConfig) {
        val previous = credentials.current()
        val isSameAccount = previous?.serverUrl == config.credentials.serverUrl &&
            previous.user == config.credentials.user
        if (!isSameAccount) {
            forgetClients()
            clearPhotos()
        }
        // A setup without a place keeps the one chosen in the settings
        settings.updateSources { it.keepPlaceFor(config.sources) }
        config.settings?.let { taken -> settings.update { taken } }
        credentials.save(config.credentials)
        scheduler.schedule(settings.currentSettings().syncIntervalMinutes)
        scheduler.syncNow()
        scheduler.refreshInfoNow()
    }

    private fun FrameSources.keepPlaceFor(next: FrameSources): FrameSources =
        next.copy(weatherPlace = next.weatherPlace ?: weatherPlace)

    /** Removes the account and everything loaded with it from the device. */
    suspend fun disconnect() {
        scheduler.cancelAll()
        forgetClients()
        credentials.clear()
        settings.clearSources()
        clearPhotos()
        info.refresh(isForced = true)
        files.retainOnly(emptySet())
    }

    private suspend fun forgetClients() {
        access.forgetAll()
        notes.clear()
    }

    private suspend fun clearPhotos() {
        database.folders().deleteAll()
        database.photos().deleteAll()
        marks.clear()
    }
}

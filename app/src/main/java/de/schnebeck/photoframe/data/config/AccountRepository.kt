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
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.system.TextLanguage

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
    private val texts: TextLanguage,
) {
    /** Stores a tested configuration. Photos of another account are removed first. */
    suspend fun activate(config: FrameConfig) {
        val previous = credentials.current()
        if (!config.credentials.isAccountOf(previous)) {
            forgetClients()
            clearPhotos()
            marks.await()
        }
        // A setup without a place keeps the one chosen in the settings
        settings.updateSources { it.keepPlaceFor(config.sources) }
        config.settings?.let { taken -> settings.update { taken } }
        if (previous == null) {
            settings.initialize { it.suitedTo(texts.isGerman) }
        }
        credentials.save(config.credentials)
        scheduler.schedule(settings.currentSettings().syncIntervalMinutes)
        scheduler.syncNow()
        scheduler.refreshInfoNow()
    }

    /** What the frame already shows from the account of [login], without the place, which [activate] keeps. */
    suspend fun knownSources(login: FrameCredentials): FrameSources? =
        if (login.isAccountOf(credentials.current())) {
            settings.currentSources().copy(weatherPlace = null)
        } else {
            null
        }

    private fun FrameCredentials.isAccountOf(other: FrameCredentials?): Boolean =
        serverUrl == other?.serverUrl && user == other.user

    /** All headlines are in German. */
    private fun FrameSettings.suitedTo(isGerman: Boolean): FrameSettings =
        copy(interludes = interludes.copy(hasNews = isGerman))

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

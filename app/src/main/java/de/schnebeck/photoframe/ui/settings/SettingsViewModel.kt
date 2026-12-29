// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.data.config.AccountRepository
import de.schnebeck.photoframe.data.config.ConfigValidator
import de.schnebeck.photoframe.data.config.CredentialState
import de.schnebeck.photoframe.data.config.CredentialStore
import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.info.InfoRepository
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.SyncCoordinator
import de.schnebeck.photoframe.data.sync.SyncStatus
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.domain.config.ConfigError
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.system.LightSensor
import de.schnebeck.photoframe.system.NightRest
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Everything the settings pages show. */
data class SettingsState(
    val settings: FrameSettings,
    val sources: FrameSources,
    val account: CredentialState,
    val connection: ConnectionInfo,
)

data class ConnectionInfo(
    val sync: SyncStatus,
    val lastSync: Instant?,
    val photoCount: Int,
)

/** Photos with a heart and hidden photos. */
data class MarkedPhotos(
    val favoriteCount: Int = 0,
    val hidden: List<Photo> = emptyList(),
)

class SettingsViewModel(
    private val account: AccountRepository,
    private val repository: SettingsRepository,
    private val scheduler: WorkScheduler,
    private val lightSensor: LightSensor,
    private val night: NightRest,
    credentials: CredentialStore,
    photos: PhotoRepository,
    private val marks: PhotoMarkStore,
    sync: SyncCoordinator,
    info: InfoRepository,
) : ViewModel() {
    private val connection = combine(sync.status, repository.lastSync, photos.stored) { status, last, list ->
        ConnectionInfo(status, last, list.size)
    }

    /** Null until the stored settings have been read. */
    val state: StateFlow<SettingsState?> =
        combine(repository.settings, repository.sources, credentials.state, connection, ::SettingsState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(KEEP_ALIVE_MILLIS), null)

    val birthdayCount: Flow<Int> = info.info.map { it.birthdays.size }.distinctUntilChanged()
    val markedPhotos: Flow<MarkedPhotos> = photos.stored.map { list ->
        MarkedPhotos(list.count { it.isFavorite && !it.isHidden }, list.filter { it.isHidden })
    }

    val hasLightSensor: Boolean = lightSensor.isAvailable
    val canSwitchOff: Boolean
        get() = night.isPossible
    val lux: Flow<Float> = lightSensor.readings

    fun update(change: (FrameSettings) -> FrameSettings) {
        viewModelScope.launch { repository.update(change) }
    }

    /** A source rests while nothing shows it, so its data are fetched when that changes. */
    fun updateAndLoad(change: (FrameSettings) -> FrameSettings) {
        viewModelScope.launch {
            repository.update(change)
            scheduler.refreshInfoNow()
        }
    }

    /** Videos that nobody wants to see give their space back, and others have to be fetched first. */
    fun updateAndSync(change: (FrameSettings) -> FrameSettings) {
        viewModelScope.launch {
            repository.update(change)
            scheduler.syncNow()
        }
    }

    fun onSyncIntervalChanged(minutes: Int) {
        viewModelScope.launch {
            repository.update { it.copy(syncIntervalMinutes = minutes) }
            scheduler.schedule(minutes)
        }
    }

    /** Stores valid sources and loads what has changed; otherwise returns what is wrong. */
    fun saveSources(sources: FrameSources): ConfigError? {
        ConfigValidator.sourcesError(sources)?.let { return it }
        viewModelScope.launch {
            val previous = repository.currentSources()
            repository.saveSources(sources)
            val withNewFolders = previous.copy(folders = sources.folders, deepFolders = sources.deepFolders)
            if (withNewFolders != previous) {
                scheduler.syncNow()
            }
            if (withNewFolders != sources) {
                scheduler.refreshInfoNow()
            }
        }
        return null
    }

    fun onShowAgain(photo: Photo) {
        viewModelScope.launch { marks.setHidden(setOf(photo.id), isHidden = false) }
    }

    fun onSyncNow() {
        scheduler.syncNow()
        scheduler.refreshInfoNow()
    }

    fun onDisconnect() {
        viewModelScope.launch { account.disconnect() }
    }

    private companion object {
        const val KEEP_ALIVE_MILLIS = 5_000L
    }
}

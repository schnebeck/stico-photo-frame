// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.data.info.InfoRepository
import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.domain.notes.FrameNote
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Holds weather, birthdays and read notes for the overlays. */
class OverlayViewModel(
    repository: InfoRepository,
    settings: SettingsRepository,
    noteRepository: NoteRepository,
) : ViewModel() {
    val info: StateFlow<FrameInfo> =
        repository.info.stateIn(viewModelScope, SharingStarted.Eagerly, FrameInfo())

    /** Null if no place for the weather is chosen. */
    val place: StateFlow<WeatherPlace?> =
        settings.sources.map { it.weatherPlace }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val notes: StateFlow<List<FrameNote>> =
        noteRepository.read.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            repository.loadStored()
            repository.refresh(isForced = false)
        }
    }
}

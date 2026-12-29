// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.data.info.PlaceFinder
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.system.DeviceLocation
import de.schnebeck.photoframe.system.TextLanguage
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Progress of the search for a place. */
sealed interface PlaceSearch {
    data object Idle : PlaceSearch

    data object Running : PlaceSearch

    data class Found(val places: List<WeatherPlace>) : PlaceSearch

    data class Failed(val reason: PlaceProblem) : PlaceSearch
}

enum class PlaceProblem {
    NOTHING_FOUND,
    NO_ANSWER,
    NO_POSITION,
    NOT_ALLOWED,
}

/** Finds the place for the weather by name or with the location service. */
class PlaceViewModel(
    private val finder: PlaceFinder,
    private val texts: TextLanguage,
    private val location: DeviceLocation,
    private val settings: SettingsRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {
    private val mutableSearch = MutableStateFlow<PlaceSearch>(PlaceSearch.Idle)
    val search: StateFlow<PlaceSearch> = mutableSearch.asStateFlow()
    private var job: Job? = null

    fun onSearch(name: String) {
        if (name.isBlank()) {
            return
        }
        run {
            try {
                val places = finder.find(name, texts.code)
                if (places.isEmpty()) PlaceSearch.Failed(PlaceProblem.NOTHING_FOUND) else PlaceSearch.Found(places)
            } catch (_: IOException) {
                PlaceSearch.Failed(PlaceProblem.NO_ANSWER)
            }
        }
    }

    fun onUseDevicePosition(isAllowed: Boolean) {
        if (!isAllowed) {
            mutableSearch.value = PlaceSearch.Failed(PlaceProblem.NOT_ALLOWED)
            return
        }
        run {
            val point = location.determine()
            if (point == null) {
                PlaceSearch.Failed(PlaceProblem.NO_POSITION)
            } else {
                save(WeatherPlace(name = "", point = point, isDevicePosition = true))
                PlaceSearch.Idle
            }
        }
    }

    /** Null removes the place and with it the weather. */
    fun onChoose(place: WeatherPlace?) = run {
        save(place)
        PlaceSearch.Idle
    }

    private suspend fun save(place: WeatherPlace?) {
        settings.updateSources { it.copy(weatherPlace = place) }
        scheduler.refreshInfoNow()
    }

    /** Only the latest request counts. */
    private fun run(action: suspend () -> PlaceSearch) {
        job?.cancel()
        job = viewModelScope.launch {
            mutableSearch.value = PlaceSearch.Running
            mutableSearch.value = action()
        }
    }
}

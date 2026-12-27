// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.GeoPoint
import de.schnebeck.photoframe.domain.model.WeatherPlace

/** Turns the chosen place into a position. */
class PlaceResolver(
    private val finder: PlaceFinder,
    private val settings: SettingsRepository,
    private val devicePosition: () -> GeoPoint?,
) {
    suspend fun pointOf(place: WeatherPlace, language: String): GeoPoint {
        val point = when {
            place.isDevicePosition -> devicePosition() ?: place.point
            else -> place.point ?: resolve(place, language)
        }
        return point ?: throw MalformedResponseException("No position for the place")
    }

    /** A setup code names the place only; the first match is kept for all later requests. */
    private suspend fun resolve(place: WeatherPlace, language: String): GeoPoint? {
        val stored = settings.currentSources().weatherPlace
        if (stored?.name == place.name && stored.point != null) {
            return stored.point
        }
        val match = finder.find(place.name, language).firstOrNull()?.copy(name = place.name) ?: return null
        settings.updateSources { if (it.weatherPlace == place) it.copy(weatherPlace = match) else it }
        return match.point
    }
}

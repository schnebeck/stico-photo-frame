// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.model.WeatherPlace

/** Loads the forecast for the chosen place or for the position of the device. */
class WeatherSource(private val fetcher: SourceFetcher, private val places: PlaceResolver) {
    suspend fun load(place: WeatherPlace, language: String): String =
        fetcher.fetchText(OpenMeteo.urlFor(places.pointOf(place, language)), credentials = null)
}

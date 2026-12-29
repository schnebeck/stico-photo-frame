// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.config

import de.schnebeck.photoframe.domain.config.ConfigError
import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.config.SettingsLimits
import de.schnebeck.photoframe.domain.info.TextSanitizer
import de.schnebeck.photoframe.domain.model.GeoPoint
import de.schnebeck.photoframe.domain.model.WeatherPlace
import kotlinx.serialization.SerializationException

/** Reads the JSON document of a setup code or the login code of a Nextcloud and checks everything in it. */
object QrConfigParser {
    private const val MAX_PAYLOAD_LENGTH = 8_192
    private const val MAX_PLACE_LENGTH = 80
    private const val MAX_LATITUDE = 90.0
    private const val MAX_LONGITUDE = 180.0

    fun parse(payload: String): ConfigResult {
        if (payload.length > MAX_PAYLOAD_LENGTH) {
            return ConfigResult.Invalid(ConfigError.NOT_A_FRAME_CODE)
        }
        NextcloudLoginCode.parse(payload)?.let { return check(it) }
        val decoded = try {
            QrPayload.json.decodeFromString<QrPayload>(payload)
        } catch (_: SerializationException) {
            return ConfigResult.Invalid(ConfigError.NOT_A_FRAME_CODE)
        } catch (_: IllegalArgumentException) {
            return ConfigResult.Invalid(ConfigError.NOT_A_FRAME_CODE)
        }
        val result = ConfigValidator.validate(decoded.toRaw())
        if (result !is ConfigResult.Valid) {
            return result
        }
        val sources = result.config.sources
        return ConfigResult.Valid(
            result.config.copy(
                sources = sources.copy(weatherPlace = decoded.place?.let(::checked) ?: sources.weatherPlace),
                settings = decoded.settings?.let(SettingsLimits::apply),
            ),
        )
    }

    private fun check(login: NextcloudLogin): ConfigResult {
        val result = ConfigValidator.validate(RawConfig(login.server, login.user, login.password, emptyList()))
        return if (result is ConfigResult.WithoutFolders) result.copy(isOneTime = login.isOneTime) else result
    }

    /** A place without a usable position is looked up by its name; without both there is none. */
    private fun checked(place: WeatherPlace): WeatherPlace? {
        val clean = place.copy(
            name = TextSanitizer.singleLine(place.name, MAX_PLACE_LENGTH),
            region = TextSanitizer.singleLine(place.region, MAX_PLACE_LENGTH),
            point = place.point?.takeIf(::isOnEarth),
        )
        return clean.takeIf { it.name.isNotEmpty() || it.isDevicePosition }
    }

    private fun isOnEarth(point: GeoPoint): Boolean =
        point.latitude in -MAX_LATITUDE..MAX_LATITUDE && point.longitude in -MAX_LONGITUDE..MAX_LONGITUDE
}

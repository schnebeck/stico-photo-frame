// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.config

import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.domain.model.WeatherPlace
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/** JSON document of a setup code. People write the first fields by hand, a frame adds the last two. */
@Serializable
internal data class QrPayload(
    val url: String,
    val user: String,
    val appPassword: String,
    val folders: List<String> = emptyList(),
    /** Those of the [folders] whose subfolders count as well. */
    val withSubfolders: List<String> = emptyList(),
    /** Name of a place; anything else in this field is ignored. */
    val weather: JsonElement? = null,
    val birthdayIcsUrl: String? = null,
    val quotesPath: String? = null,
    /** Place with its position, as another frame knows it. */
    val place: WeatherPlace? = null,
    /** Settings of another frame. */
    val settings: FrameSettings? = null,
) {
    fun toRaw() = RawConfig(
        url = url,
        user = user,
        appPassword = appPassword,
        folders = folders,
        withSubfolders = withSubfolders,
        weatherPlace = (weather as? JsonPrimitive)?.takeIf { it.isString }?.content,
        birthdayIcsUrl = birthdayIcsUrl,
        quotesSource = quotesPath,
    )

    companion object {
        /** Unknown fields and unknown choices of a newer version do not spoil the rest. */
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }
}

/** Writes the setup code with which another device takes over account, sources and settings. */
object QrConfigWriter {
    /** Values that equal their defaults are left out, which keeps the code coarse and easy to scan. */
    fun write(credentials: FrameCredentials, sources: FrameSources, settings: FrameSettings): String =
        QrPayload.json.encodeToString(
            QrPayload(
                url = credentials.serverUrl,
                user = credentials.user,
                appPassword = credentials.appPassword,
                folders = sources.folders,
                withSubfolders = sources.deepFolders.toList(),
                birthdayIcsUrl = sources.birthdayIcsUrl,
                quotesPath = sources.quotesSource,
                place = sources.weatherPlace,
                settings = settings.takeIf { it != FrameSettings() },
            ),
        )
}

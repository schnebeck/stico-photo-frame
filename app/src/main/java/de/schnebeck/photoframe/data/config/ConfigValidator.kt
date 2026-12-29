// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.config

import de.schnebeck.photoframe.domain.config.ConfigError
import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.model.FrameConfig
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.domain.model.WeatherPlace
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Unchecked input of a QR code or of the manual form. */
data class RawConfig(
    val url: String,
    val user: String,
    val appPassword: String,
    val folders: List<String>,
    val withSubfolders: Collection<String> = emptyList(),
    val weatherPlace: String? = null,
    val birthdayIcsUrl: String? = null,
    val quotesSource: String? = null,
)

/** Normalises raw input and accepts only values that are safe to build requests from. */
object ConfigValidator {
    private const val HTTPS_PREFIX = "https://"
    private const val SCHEME_SEPARATOR = "://"
    private val pagePaths = listOf("/index.php", "/login", "/apps", "/remote.php")

    fun validate(raw: RawConfig): ConfigResult {
        val url = parseServerUrl(raw.url)
        val folders = raw.folders.filter { it.isNotBlank() }.map { normalizeFolder(it) ?: "" }.distinct()
        val sources = FrameSources(
            folders = folders,
            deepFolders = raw.withSubfolders.mapNotNull { normalizeFolder(it) }.filter { it in folders }.toSet(),
            weatherPlace = raw.weatherPlace.trimToNull()?.let { WeatherPlace(it) },
            birthdayIcsUrl = raw.birthdayIcsUrl.trimToNull(),
            quotesSource = raw.quotesSource.trimToNull()?.let { normalizeSource(it) ?: "" },
        )
        val error = when {
            url == null -> ConfigError.URL_INVALID
            !url.isHttps -> ConfigError.URL_NOT_HTTPS
            raw.user.isBlank() -> ConfigError.USER_MISSING
            raw.appPassword.isBlank() -> ConfigError.PASSWORD_MISSING
            else -> sourcesError(sources)
        }
        if (url == null || (error != null && error != ConfigError.NO_FOLDERS)) {
            return ConfigResult.Invalid(error ?: ConfigError.URL_INVALID)
        }
        val credentials = FrameCredentials(
            serverUrl = url.toString().trimEnd('/'),
            user = raw.user.trim(),
            appPassword = raw.appPassword.trim(),
        )
        val config = FrameConfig(credentials, sources)
        return if (error == null) ConfigResult.Valid(config) else ConfigResult.WithoutFolders(config)
    }

    /** Checks normalised sources; null means that all of them are usable. */
    fun sourcesError(sources: FrameSources): ConfigError? = when {
        sources.folders.isEmpty() -> ConfigError.NO_FOLDERS
        sources.folders.any { it.isEmpty() } -> ConfigError.FOLDER_INVALID
        sources.birthdayIcsUrl?.let { isHttpsUrl(it) } == false -> ConfigError.SOURCE_URL_INVALID
        sources.quotesSource?.isEmpty() == true -> ConfigError.SOURCE_URL_INVALID
        else -> null
    }

    /** Absolute path without a trailing slash, or null if it contains relative segments. */
    fun normalizeFolder(input: String): String? {
        val segments = input.trim().split('/').filter { it.isNotEmpty() }
        if (segments.any { it == "." || it == ".." }) {
            return null
        }
        return "/" + segments.joinToString("/")
    }

    /** An https URL stays as it is, everything else is a path inside the Nextcloud. */
    fun normalizeSource(input: String): String? {
        val source = input.trim()
        if (SCHEME_SEPARATOR in source) {
            return source.takeIf { isHttpsUrl(it) }
        }
        return normalizeFolder(source)?.takeIf { it.length > 1 }
    }

    fun isHttpsUrl(input: String): Boolean = input.toHttpUrlOrNull()?.isHttps == true

    private fun parseServerUrl(input: String): HttpUrl? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return null
        }
        val absolute = if (SCHEME_SEPARATOR in trimmed) trimmed else HTTPS_PREFIX + trimmed
        val url = absolute.toHttpUrlOrNull() ?: return null
        val base = pagePaths.fold(url.encodedPath) { path, page -> path.substringBefore(page) }
        return url.newBuilder()
            .username("")
            .password("")
            .encodedPath("/" + base.trim('/'))
            .query(null)
            .fragment(null)
            .build()
    }

    private fun String?.trimToNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}

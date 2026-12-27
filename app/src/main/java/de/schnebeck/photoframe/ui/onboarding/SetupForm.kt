// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.onboarding

import de.schnebeck.photoframe.data.config.ConfigValidator
import de.schnebeck.photoframe.data.config.RawConfig
import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.model.FrameConfig
import de.schnebeck.photoframe.domain.model.FrameSources

/** Text fields of the manual setup. */
data class SetupForm(
    val url: String = "",
    val user: String = "",
    val appPassword: String = "",
    val folders: String = "",
    /** Optional sources of a scanned code; the form does not show them. */
    val optionalSources: FrameSources = FrameSources(),
) {
    fun toConfig(): ConfigResult = ConfigValidator.validate(
        RawConfig(
            url = url,
            user = user,
            appPassword = appPassword,
            folders = folders.split(*folderSeparators),
            weatherPlace = optionalSources.weatherPlace?.name,
            birthdayIcsUrl = optionalSources.birthdayIcsUrl,
            quotesSource = optionalSources.quotesSource,
        ),
    )

    companion object {
        private val folderSeparators = charArrayOf(',', ';', '\n')

        fun from(config: FrameConfig) = SetupForm(
            url = config.credentials.serverUrl,
            user = config.credentials.user,
            appPassword = config.credentials.appPassword,
            folders = config.sources.folders.joinToString(", "),
            optionalSources = config.sources,
        )
    }
}

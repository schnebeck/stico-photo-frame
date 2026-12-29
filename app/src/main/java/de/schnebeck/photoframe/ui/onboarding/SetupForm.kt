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
    /** Folders picked from the list of the account, in addition to the typed ones. */
    val chosenFolders: List<String> = emptyList(),
    /** Folders whose subfolders count as well. */
    val deepFolders: Set<String> = emptySet(),
    /** Optional sources of a scanned code; the form does not show them. */
    val optionalSources: FrameSources = FrameSources(),
) {
    val hasFolders: Boolean
        get() = chosenFolders.isNotEmpty() || folders.isNotBlank()

    fun toggled(folder: String): SetupForm =
        copy(chosenFolders = if (folder in chosenFolders) chosenFolders - folder else chosenFolders + folder)

    /** Takes the subfolders of a chosen [folder] in or leaves them out. */
    fun reaching(folder: String, isDeep: Boolean): SetupForm =
        copy(deepFolders = if (isDeep) deepFolders + folder else deepFolders - folder)

    fun toConfig(): ConfigResult = ConfigValidator.validate(
        RawConfig(
            url = url,
            user = user,
            appPassword = appPassword,
            folders = chosenFolders + folders.split(*folderSeparators),
            withSubfolders = deepFolders,
            weatherPlace = optionalSources.weatherPlace?.name,
            birthdayIcsUrl = optionalSources.birthdayIcsUrl,
            quotesSource = optionalSources.quotesSource,
        ),
    )

    companion object {
        private val folderSeparators = charArrayOf(',', ';', '\n')

        /** Folders of [config] that the account has [offered] appear as chosen ones, all others as text. */
        fun from(config: FrameConfig, offered: List<String> = emptyList()) = SetupForm(
            url = config.credentials.serverUrl,
            user = config.credentials.user,
            appPassword = config.credentials.appPassword,
            folders = config.sources.folders.filterNot { it in offered }.joinToString(", "),
            chosenFolders = config.sources.folders.filter { it in offered },
            deepFolders = config.sources.deepFolders,
            optionalSources = config.sources,
        )
    }
}

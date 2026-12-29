// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.config

import de.schnebeck.photoframe.domain.model.FrameConfig

/** Reasons why a configuration is refused before any request is sent. */
enum class ConfigError {
    NOT_A_FRAME_CODE,
    URL_INVALID,
    URL_NOT_HTTPS,
    USER_MISSING,
    PASSWORD_MISSING,
    NO_FOLDERS,
    FOLDER_INVALID,
    SOURCE_URL_INVALID,
}

sealed interface ConfigResult {
    data class Valid(val config: FrameConfig) : ConfigResult

    /**
     * Access data without a photo folder; the folders in [config] are empty. With [isOneTime] the
     * password only serves to get a lasting one.
     */
    data class WithoutFolders(val config: FrameConfig, val isOneTime: Boolean = false) : ConfigResult

    data class Invalid(val error: ConfigError) : ConfigResult
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.webdav

import de.schnebeck.photoframe.data.net.toConnectionError
import de.schnebeck.photoframe.domain.config.ConnectionError
import de.schnebeck.photoframe.domain.config.ConnectionResult
import de.schnebeck.photoframe.domain.model.FrameConfig
import java.io.IOException

/** Checks an account by asking for each configured folder. */
class ConnectionTester(private val webDav: WebDavClient) {
    suspend fun test(config: FrameConfig): ConnectionResult {
        for (folder in config.sources.folders) {
            try {
                webDav.folderEtag(config.credentials, folder)
            } catch (e: IOException) {
                val error = e.toConnectionError()
                val detail = if (error == ConnectionError.FOLDER_NOT_FOUND) folder else e.message
                return ConnectionResult.Failed(error, detail)
            }
        }
        return ConnectionResult.Ok
    }
}

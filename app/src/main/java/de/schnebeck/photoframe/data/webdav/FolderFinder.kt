// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6
package de.schnebeck.photoframe.data.webdav

import de.schnebeck.photoframe.data.net.toConnectionError
import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.config.ConnectionError
import de.schnebeck.photoframe.domain.config.ConnectionResult
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.link.LinkLayout
import java.io.IOException
import java.text.Collator

/** Outcome of a login with access data that name no photo folder. */
sealed interface FolderLookup {
    /** [credentials] hold the lasting password, [folders] the paths the account offers. */
    data class Found(val credentials: FrameCredentials, val folders: List<String>) : FolderLookup

    data class Failed(val reason: ConnectionResult.Failed) : FolderLookup

    /** The one-time code has been used or is too old. */
    data object CodeExpired : FolderLookup

    /** The login is right, but its name is not the one of the account, for instance an e-mail address. */
    data class AccountUnknown(val user: String) : FolderLookup
}

/** Signs in and lists the folders at the top of the account. */
class FolderFinder(
    private val webDav: WebDavClient,
    private val oneTimeLogin: OneTimeLogin,
) {
    suspend fun find(login: ConfigResult.WithoutFolders): FolderLookup {
        val scanned = login.config.credentials
        val credentials = try {
            if (login.isOneTime) oneTimeLogin.exchange(scanned) else scanned
        } catch (e: IOException) {
            val error = e.toConnectionError()
            return if (error == ConnectionError.UNAUTHORIZED) FolderLookup.CodeExpired else failed(error, e)
        }
        return try {
            FolderLookup.Found(credentials, offered(webDav.folders(credentials)))
        } catch (e: IOException) {
            val error = e.toConnectionError()
            if (error == ConnectionError.FOLDER_NOT_FOUND) {
                FolderLookup.AccountUnknown(credentials.user)
            } else {
                failed(error, e)
            }
        }
    }

    /** The folder for the exchange with the phones holds no photos to choose. */
    private fun offered(folders: List<String>): List<String> =
        folders.filter { it != "/" + LinkLayout.ROOT }.sortedWith(Collator.getInstance())

    private fun failed(error: ConnectionError, cause: IOException) =
        FolderLookup.Failed(ConnectionResult.Failed(error, cause.message))
}

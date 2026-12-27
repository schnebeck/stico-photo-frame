// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.slideshow.FAVORITES_FOLDER

/** Names of the clients whose photos are in the folder with this path. */
val LocalClientFolders = staticCompositionLocalOf { emptyMap<String, String>() }

/** Last part of a folder path in readable form; root folder and favourites have names of their own. */
@Composable
fun folderName(path: String): String {
    if (path == FAVORITES_FOLDER) {
        return stringResource(R.string.folder_favorites)
    }
    LocalClientFolders.current[path]?.let { return stringResource(R.string.folder_client, it) }
    val leaf = path.substringAfterLast('/').replace('_', ' ').trim()
    return leaf.ifEmpty { stringResource(R.string.folder_root) }
}

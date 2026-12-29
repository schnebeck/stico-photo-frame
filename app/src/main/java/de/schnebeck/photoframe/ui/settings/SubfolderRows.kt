// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import de.schnebeck.photoframe.ui.settings.rows.SwitchRow

/** One switch for each of the [folders] that takes its subfolders in. */
@Composable
fun SubfolderRows(
    folders: List<String>,
    deepFolders: Set<String>,
    isEnabled: Boolean = true,
    onChange: (folder: String, isDeep: Boolean) -> Unit,
) {
    if (folders.isEmpty()) {
        return
    }
    GroupTitle(stringResource(R.string.subfolders_title))
    folders.forEach { folder ->
        val isDeep = folder in deepFolders
        SwitchRow(
            title = folder,
            isChecked = isDeep,
            hint = stringResource(if (isDeep) R.string.subfolders_on else R.string.subfolders_off),
            isEnabled = isEnabled,
        ) { onChange(folder, it) }
    }
}

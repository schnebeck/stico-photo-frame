// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.slideshow.FAVORITES_FOLDER
import de.schnebeck.photoframe.ui.common.folderName

private const val FOLDERS_PER_LINE = 3
private const val FOLDERS_PER_NARROW_LINE = 2

/** Choice of the folder and the way to notes and settings, one step away from the overview. */
@Composable
fun MorePage(
    folders: List<String>,
    activeFolder: String?,
    hasNotes: Boolean,
    colors: PageColors,
    actions: FrameActions,
) {
    PageLayout(
        colors = colors,
        onClose = actions::close,
        buttons = { style ->
            val modifier = Modifier.weight(1f)
            val open = { actions.open(FramePage.Overview) }
            BigButton(stringResource(CoreR.string.page_overview), style, open, modifier, CoreR.drawable.ic_calendar)
            if (hasNotes) {
                val openNotes = { actions.open(FramePage.KeptNotes) }
                BigButton(stringResource(R.string.notes_kept), style, openNotes, modifier, CoreR.drawable.ic_note)
            }
            val settings = stringResource(R.string.settings_title)
            BigButton(settings, style, actions::openSettings, modifier, CoreR.drawable.ic_settings)
        },
    ) { style ->
        val perLine = if (style.isWide) FOLDERS_PER_LINE else FOLDERS_PER_NARROW_LINE
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap)) {
            Text(stringResource(R.string.menu_folders_title), style = style.title)
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(style.gap),
            ) {
                (listOf(null) + folders).chunked(perLine).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
                        line.forEach { folder ->
                            FolderButton(folder, folder == activeFolder, style, actions, Modifier.weight(1f))
                        }
                        repeat(perLine - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderButton(
    folder: String?,
    isActive: Boolean,
    style: PageStyle,
    actions: FrameActions,
    modifier: Modifier,
) = BigButton(
    text = if (folder == null) stringResource(R.string.folder_all) else folderName(folder),
    style = style,
    onClick = { actions.selectFolder(folder) },
    modifier = modifier,
    icon = if (folder == FAVORITES_FOLDER) CoreR.drawable.ic_heart else null,
    look = if (isActive) ButtonLook.SELECTED else ButtonLook.PLAIN,
)

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.data.sync.SyncStatus
import de.schnebeck.photoframe.ui.common.folderName
import de.schnebeck.photoframe.ui.common.syncSummary
import de.schnebeck.photoframe.ui.theme.FrameColors

private val EmptyPadding = 48.dp
private val EmptySpacing = 20.dp

/** Shown as long as there is no photo: what the sync is doing or why nothing arrives. */
@Composable
fun EmptyFrame(status: SyncStatus, activeFolder: String?, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(FrameColors.Night).padding(EmptyPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EmptySpacing, Alignment.CenterVertically),
    ) {
        if (status.isRunning) {
            CircularProgressIndicator()
        }
        val title = if (activeFolder == null) {
            stringResource(R.string.empty_title)
        } else {
            stringResource(R.string.empty_folder_title, folderName(activeFolder))
        }
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = syncSummary(status) ?: stringResource(R.string.empty_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

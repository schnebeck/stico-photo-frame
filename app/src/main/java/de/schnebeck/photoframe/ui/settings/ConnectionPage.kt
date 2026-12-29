// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.data.config.ConfigValidator
import de.schnebeck.photoframe.data.config.CredentialState
import de.schnebeck.photoframe.data.config.QrConfigWriter
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.syncSummary
import de.schnebeck.photoframe.ui.onboarding.textId
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import de.schnebeck.photoframe.ui.settings.rows.InfoRow
import de.schnebeck.photoframe.ui.settings.rows.SliderRow
import de.schnebeck.photoframe.ui.settings.rows.TextRow
import java.time.ZoneId

/** Account, folders and sync. */
@Composable
fun ConnectionPage(state: SettingsState, viewModel: SettingsViewModel, onSetup: () -> Unit) {
    val account = (state.account as? CredentialState.Present)?.credentials
    if (account != null) {
        InfoRow(
            stringResource(R.string.connection_account),
            stringResource(R.string.connection_account_value, account.user, account.serverUrl),
        )
    }
    val resources = LocalResources.current
    TextRow(
        title = stringResource(R.string.setup_folders),
        value = state.sources.folders.joinToString("\n"),
        hint = stringResource(R.string.connection_folders_hint),
        isSingleLine = false,
    ) { text ->
        val folders = text.lines().filter { it.isNotBlank() }
            .map { ConfigValidator.normalizeFolder(it).orEmpty() }
            .distinct()
        viewModel.saveSources(state.sources.choosing(folders))?.let { resources.getString(it.textId()) }
    }
    SubfolderRows(state.sources.folders, state.sources.deepFolders) { folder, isDeep ->
        viewModel.saveSources(state.sources.reaching(folder, isDeep))
    }

    GroupTitle(stringResource(R.string.connection_sync))
    ActionRow(
        title = stringResource(R.string.connection_sync_now),
        hint = syncSummary(state.connection.sync) ?: lastSyncText(state.connection),
        onClick = viewModel::onSyncNow,
    )
    InfoRow(
        stringResource(R.string.connection_stored),
        pluralStringResource(
            R.plurals.connection_photo_count,
            state.connection.photoCount,
            state.connection.photoCount,
        ),
    )
    SliderRow(
        title = stringResource(R.string.connection_interval),
        values = FrameSettings.SYNC_MINUTES_CHOICES,
        selected = state.settings.syncIntervalMinutes,
        label = { intervalText(it) },
        onChange = viewModel::onSyncIntervalChanged,
    )

    GroupTitle(stringResource(R.string.connection_change))
    ActionRow(
        title = stringResource(R.string.connection_setup),
        hint = stringResource(R.string.connection_setup_hint),
        onClick = onSetup,
    )
    if (account != null) {
        TransferRow { QrConfigWriter.write(account, state.sources, state.settings) }
    }
    DisconnectRow(viewModel::onDisconnect)
}

@Composable
private fun lastSyncText(connection: ConnectionInfo): String {
    val formats = rememberClockFormats()
    val time = connection.lastSync?.atZone(ZoneId.systemDefault())
        ?: return stringResource(R.string.connection_never_synced)
    return stringResource(R.string.connection_last_sync, formats.day.format(time), formats.time.format(time))
}

@Composable
private fun DisconnectRow(onDisconnect: () -> Unit) {
    var isAsking by remember { mutableStateOf(false) }
    ActionRow(
        title = stringResource(R.string.connection_disconnect),
        hint = stringResource(R.string.connection_disconnect_hint),
    ) { isAsking = true }
    if (isAsking) {
        AlertDialog(
            onDismissRequest = { isAsking = false },
            title = { Text(stringResource(R.string.connection_disconnect_question)) },
            text = { Text(stringResource(R.string.connection_disconnect_hint)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isAsking = false
                        onDisconnect()
                    },
                ) { Text(stringResource(R.string.connection_disconnect)) }
            },
            dismissButton = {
                TextButton(onClick = { isAsking = false }) { Text(stringResource(CoreR.string.action_cancel)) }
            },
        )
    }
}

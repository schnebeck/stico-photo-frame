// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings.clients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.data.link.ClientRecord
import de.schnebeck.photoframe.data.link.ClientStatus
import de.schnebeck.photoframe.ui.settings.rows.SwitchRow

private val PartSpacing = 12.dp

/** Asks before a client is locked out, or before the photos of a former client are deleted. */
@Composable
fun ExcludeDialog(
    client: ClientRecord,
    photoCount: (ClientRecord) -> Int,
    invited: List<ClientRecord>,
    onExclude: (clients: List<ClientRecord>, dropsPhotos: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val isActive = client.status == ClientStatus.ACTIVE
    var dropsPhotos by remember { mutableStateOf(!isActive) }
    // Whoever took over a manager may have invited further clients
    var takesInvited by remember { mutableStateOf(true) }
    val clients = if (takesInvited) invited + client else listOf(client)
    val count = clients.sumOf(photoCount)
    val title = if (isActive) R.string.exclude_question else R.string.exclude_photos_question
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(title, client.name)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PartSpacing),
            ) {
                Text(stringResource(if (isActive) R.string.exclude_hint else R.string.exclude_photos_hint))
                if (isActive && count > 0) {
                    SwitchRow(
                        title = pluralStringResource(R.plurals.exclude_drop_photos, count, count),
                        isChecked = dropsPhotos,
                        hint = stringResource(R.string.exclude_drop_photos_hint),
                    ) { dropsPhotos = it }
                }
                if (invited.isNotEmpty()) {
                    SwitchRow(
                        title = stringResource(R.string.exclude_invited),
                        isChecked = takesInvited,
                        hint = invited.joinToString { it.name },
                    ) { takesInvited = it }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onExclude(clients, dropsPhotos) }) {
                Text(stringResource(if (isActive) R.string.exclude_action else R.string.exclude_photos_action))
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(CoreR.string.action_cancel)) } },
    )
}

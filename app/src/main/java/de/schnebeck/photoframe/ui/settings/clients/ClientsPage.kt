// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings.clients

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.data.link.ClientRecord
import de.schnebeck.photoframe.data.link.ClientStatus
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.ReportGap
import de.schnebeck.photoframe.ui.common.containerFactory
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import de.schnebeck.photoframe.ui.settings.rows.InfoRow
import de.schnebeck.photoframe.ui.settings.rows.TextRow


/** People who send photos to the frame or control it from their own device. */
@Composable
fun ClientsPage() {
    val viewModel = viewModel<ClientsViewModel>(
        factory = containerFactory {
            ClientsViewModel(it.clients, it.access, it.scheduler, it.photos, it.pushAlarm.gap)
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val invite by viewModel.invite.collectAsStateWithLifecycle()
    val reportGap by viewModel.reportGap.collectAsStateWithLifecycle()
    var chosen by remember { mutableStateOf<ClientRecord?>(null) }
    val current = state ?: return

    TextRow(
        title = stringResource(R.string.clients_frame_name),
        value = current.config.frameName,
        hint = stringResource(R.string.clients_frame_name_hint),
    ) { text ->
        viewModel.onFrameNameChanged(text.trim().take(ClientRecord.MAX_NAME_LENGTH))
        null
    }
    ActionRow(
        title = stringResource(R.string.invite_title),
        hint = stringResource(R.string.invite_hint),
        onClick = viewModel::onStartInvite,
    )
    reportGap?.let { gap ->
        val (title, hint) = gapTexts(gap)
        InfoRow(stringResource(title), stringResource(hint))
    }
    ClientList(current, onSelect = { chosen = it })

    invite?.let { InviteDialog(it, viewModel) }
    chosen?.let { client ->
        ExcludeDialog(
            client = client,
            photoCount = current::photoCount,
            invited = current.invitedBy(client),
            onExclude = { clients, dropsPhotos ->
                chosen = null
                viewModel.onExclude(clients, dropsPhotos)
            },
            onClose = { chosen = null },
        )
    }
}

/** Title and explanation of what is wrong with the app "Client Push". */
private fun gapTexts(gap: ReportGap): Pair<Int, Int> = when (gap) {
    ReportGap.MISSING -> R.string.clients_push_missing to R.string.clients_push_missing_hint
    ReportGap.UNANSWERED -> R.string.clients_push_unanswered to R.string.clients_push_unanswered_hint
    ReportGap.MUTE -> R.string.clients_push_mute to R.string.clients_push_mute_hint
}

@Composable
private fun ClientList(state: ClientsState, onSelect: (ClientRecord) -> Unit) {
    val (active, former) = state.config.clients.partition { it.status == ClientStatus.ACTIVE }
    GroupTitle(stringResource(R.string.clients_title))
    if (active.isEmpty()) {
        InfoRow(stringResource(R.string.clients_none), stringResource(R.string.clients_none_hint))
    }
    active.forEach { client ->
        ActionRow(client.name, clientHint(state, client), stringResource(R.string.exclude_action)) { onSelect(client) }
    }
    if (former.isNotEmpty()) {
        GroupTitle(stringResource(R.string.clients_excluded))
    }
    former.forEach { client ->
        if (client.status == ClientStatus.EXCLUDING) {
            InfoRow(client.name, stringResource(R.string.exclude_waiting))
        } else {
            val count = state.photoCount(client)
            val hint = pluralStringResource(R.plurals.clients_photos_left, count, count)
            ActionRow(client.name, hint, stringResource(R.string.exclude_photos_action)) { onSelect(client) }
        }
    }
}

@Composable
private fun clientHint(state: ClientsState, client: ClientRecord): String {
    val role = stringResource(
        if (client.role == ClientRole.MANAGER) R.string.role_manager else R.string.role_participant,
    )
    val count = state.photoCount(client)
    val photos = pluralStringResource(R.plurals.clients_photos, count, count)
    val inviter = client.invitedBy?.let { state.config.client(it)?.name }
        ?: return stringResource(R.string.clients_hint, role, photos)
    return stringResource(R.string.clients_hint_invited, role, photos, inviter)
}

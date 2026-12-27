// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings.clients

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.data.link.ClientRecord
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.ui.settings.QrCode
import de.schnebeck.photoframe.ui.settings.rows.SwitchRow
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay

/** The code opens the door to the frame, so it does not stay on display. */
private val ShownTime = 5.minutes
private val CodeWidth = 420.dp
private val PartSpacing = 12.dp

/** Asks for name and role of a new client and then shows its invitation. */
@Composable
fun InviteDialog(step: InviteStep, viewModel: ClientsViewModel) {
    var name by remember { mutableStateOf("") }
    var isManager by remember { mutableStateOf(false) }
    val frameName = stringResource(R.string.clients_default_name)
    AlertDialog(
        onDismissRequest = viewModel::onCloseInvite,
        properties = DialogProperties(dismissOnClickOutside = false, securePolicy = SecureFlagPolicy.SecureOn),
        title = { Text(stringResource(R.string.invite_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PartSpacing),
            ) {
                when (step) {
                    InviteStep.Form -> InviteForm(name, { name = it }, isManager, { isManager = it })
                    InviteStep.Creating -> Text(stringResource(R.string.invite_creating))
                    is InviteStep.Failed -> Text(stringResource(step.reason))
                    is InviteStep.Ready -> InviteCode(step, viewModel::onCloseInvite)
                }
            }
        },
        confirmButton = {
            if (step == InviteStep.Form) {
                val role = if (isManager) ClientRole.MANAGER else ClientRole.PARTICIPANT
                TextButton(
                    onClick = { viewModel.onInvite(name.trim(), role, frameName) },
                    enabled = name.isNotBlank(),
                ) { Text(stringResource(R.string.invite_action)) }
            }
        },
        dismissButton = {
            val isDone = step is InviteStep.Ready || step is InviteStep.Failed
            TextButton(onClick = viewModel::onCloseInvite) {
                Text(stringResource(if (isDone) R.string.transfer_close else CoreR.string.action_cancel))
            }
        },
    )
}

@Composable
private fun InviteForm(
    name: String,
    onName: (String) -> Unit,
    isManager: Boolean,
    onManager: (Boolean) -> Unit,
) {
    OutlinedTextField(
        value = name,
        onValueChange = { onName(it.take(ClientRecord.MAX_NAME_LENGTH)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.invite_name)) },
        singleLine = true,
    )
    SwitchRow(
        title = stringResource(R.string.role_manager),
        isChecked = isManager,
        hint = stringResource(if (isManager) R.string.role_manager_hint else R.string.role_participant_hint),
        onChange = onManager,
    )
}

@Composable
private fun InviteCode(step: InviteStep.Ready, onClose: () -> Unit) {
    val code = remember(step) { QrCode.bitmap(step.code)?.asImageBitmap() } ?: return
    LaunchedEffect(step) {
        delay(ShownTime)
        onClose()
    }
    Text(stringResource(R.string.invite_steps, step.name))
    Image(
        bitmap = code,
        contentDescription = stringResource(R.string.invite_code),
        modifier = Modifier
            .widthIn(max = CodeWidth)
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(Color.White)
            .padding(PartSpacing),
        filterQuality = FilterQuality.None,
    )
    Text(stringResource(R.string.invite_warning, step.name))
}

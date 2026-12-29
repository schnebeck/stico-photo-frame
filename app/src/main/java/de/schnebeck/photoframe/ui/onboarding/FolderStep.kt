// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6
package de.schnebeck.photoframe.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.ui.settings.SubfolderRows

private val StepMaxWidth = 560.dp
private val StepSpacing = 20.dp
private val ChipSpacing = 12.dp

/** Second step after a login code, which names the account but no photo folder. */
@Composable
fun FolderStep(
    state: OnboardingState,
    folders: List<String>,
    onFormChanged: (SetupForm) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    val form = state.form
    val isEnabled = !state.isChecking
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = StepMaxWidth),
            verticalArrangement = Arrangement.spacedBy(StepSpacing),
        ) {
            Text(stringResource(R.string.folders_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.folders_account, form.user, form.url.substringAfter("://")),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(if (folders.isEmpty()) R.string.folders_empty else R.string.folders_hint),
                style = MaterialTheme.typography.bodyLarge,
            )
            FolderChips(folders, form.chosenFolders, isEnabled) { onFormChanged(form.toggled(it)) }
            Column {
                SubfolderRows(form.chosenFolders, form.deepFolders, isEnabled) { folder, isDeep ->
                    onFormChanged(form.reaching(folder, isDeep))
                }
            }
            SetupField(
                value = form.folders,
                label = stringResource(R.string.folders_other),
                hint = stringResource(R.string.folders_other_hint),
                enabled = isEnabled,
                onDone = onSubmit,
            ) { onFormChanged(form.copy(folders = it)) }
            SetupStatus(state)
            Row(
                horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onSubmit, enabled = isEnabled && form.hasFolders) {
                    Text(stringResource(R.string.setup_connect))
                }
                TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderChips(
    folders: List<String>,
    chosen: List<String>,
    isEnabled: Boolean,
    onToggle: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(ChipSpacing)) {
        folders.forEach { folder ->
            val isChosen = folder in chosen
            FilterChip(
                selected = isChosen,
                onClick = { onToggle(folder) },
                label = { Text(folder.removePrefix("/"), style = MaterialTheme.typography.titleMedium) },
                enabled = isEnabled,
                leadingIcon = if (isChosen) {
                    { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
                } else {
                    null
                },
            )
        }
    }
}

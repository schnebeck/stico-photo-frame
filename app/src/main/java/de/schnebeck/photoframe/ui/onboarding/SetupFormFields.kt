// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR

private val FieldSpacing = 12.dp

@Composable
fun SetupFormFields(
    form: SetupForm,
    enabled: Boolean,
    onChange: (SetupForm) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(FieldSpacing)) {
        SetupField(
            value = form.url,
            label = stringResource(R.string.setup_server),
            hint = stringResource(R.string.setup_server_example),
            keyboardType = KeyboardType.Uri,
            enabled = enabled,
        ) { onChange(form.copy(url = it)) }
        SetupField(
            value = form.user,
            label = stringResource(R.string.setup_user),
            enabled = enabled,
        ) { onChange(form.copy(user = it)) }
        SetupField(
            value = form.appPassword,
            label = stringResource(R.string.setup_app_password),
            hint = stringResource(R.string.setup_app_password_hint),
            keyboardType = KeyboardType.Password,
            enabled = enabled,
        ) { onChange(form.copy(appPassword = it)) }
        SetupField(
            value = form.folders,
            label = stringResource(R.string.setup_folders),
            hint = stringResource(R.string.setup_folders_example),
            enabled = enabled,
            onDone = onSubmit,
        ) { onChange(form.copy(folders = it)) }
    }
}

@Composable
private fun SetupField(
    value: String,
    label: String,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean,
    onDone: (() -> Unit)? = null,
    onChange: (String) -> Unit,
) {
    val isPassword = keyboardType == KeyboardType.Password
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(label) },
        supportingText = hint?.let { { Text(it) } },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = keyboardType,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
    )
}

@Composable
fun SetupFormActions(
    isChecking: Boolean,
    onSubmit: () -> Unit,
    onScan: (() -> Unit)?,
    onClose: (() -> Unit)?,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(FieldSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = onSubmit, enabled = !isChecking) { Text(stringResource(R.string.setup_connect)) }
        onScan?.let { TextButton(onClick = it) { Text(stringResource(R.string.setup_use_scanner)) } }
        onClose?.let { TextButton(onClick = it) { Text(stringResource(CoreR.string.action_cancel)) } }
    }
}

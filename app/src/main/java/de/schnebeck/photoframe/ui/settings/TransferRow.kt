// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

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
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay

/** The code contains a password, so it does not stay on display. */
private val ShownTime = 3.minutes
private val CodeWidth = 420.dp
private val TextSpace = 12.dp

/** Shows a setup code with which another frame takes over account, sources and settings. */
@Composable
fun TransferRow(payload: () -> String) {
    var isOpen by remember { mutableStateOf(false) }
    ActionRow(
        title = stringResource(R.string.transfer_title),
        hint = stringResource(R.string.transfer_hint),
    ) { isOpen = true }
    if (isOpen) {
        TransferDialog(payload) { isOpen = false }
    }
}

@Composable
private fun TransferDialog(payload: () -> String, onClose: () -> Unit) {
    val code = remember { QrCode.bitmap(payload())?.asImageBitmap() }
    LaunchedEffect(Unit) {
        delay(ShownTime)
        onClose()
    }
    AlertDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        title = { Text(stringResource(R.string.transfer_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(TextSpace),
            ) {
                if (code == null) {
                    Text(stringResource(R.string.transfer_too_large))
                } else {
                    Text(stringResource(R.string.transfer_steps))
                    Image(
                        bitmap = code,
                        contentDescription = stringResource(R.string.transfer_code),
                        modifier = Modifier
                            .widthIn(max = CodeWidth)
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(Color.White)
                            .padding(TextSpace),
                        filterQuality = FilterQuality.None,
                    )
                    Text(stringResource(R.string.transfer_warning))
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.transfer_close)) } },
    )
}

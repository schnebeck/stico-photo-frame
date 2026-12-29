// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.BuildConfig
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.ui.settings.rows.InfoRow

private const val SOURCE = "https://github.com/schnebeck/stico-photo-frame"
private val PagePadding = 28.dp

/** The frame stays in front and opens no browser, so the page shows everything itself. */
@Composable
fun FrameAboutRows() {
    val app = AboutApp(stringResource(R.string.app_name), BuildConfig.VERSION_NAME, SOURCE, R.raw.aboutlibraries)
    AboutRows(app)
    InfoRow(stringResource(R.string.about_contents), stringResource(R.string.about_contents_text))
}

/** Way to the same page for a frame that is not set up and therefore has no settings. */
@Composable
fun AboutButton() {
    var isOpen by remember { mutableStateOf(false) }
    TextButton(onClick = { isOpen = true }) { Text(stringResource(R.string.about_open)) }
    if (isOpen) {
        PageDialog(stringResource(R.string.about_open), onClose = { isOpen = false }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(PagePadding)) { FrameAboutRows() }
        }
    }
}

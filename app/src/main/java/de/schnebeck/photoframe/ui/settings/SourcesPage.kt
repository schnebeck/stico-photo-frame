// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.data.config.ConfigValidator
import de.schnebeck.photoframe.data.config.CredentialState
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.ui.onboarding.textId
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import de.schnebeck.photoframe.ui.settings.rows.InfoRow
import de.schnebeck.photoframe.ui.settings.rows.TextRow

/** Origins of weather, birthdays and quotes. Birthdays and quotes need no input. */
@Composable
fun SourcesPage(state: SettingsState, viewModel: SettingsViewModel) {
    val sources = state.sources
    val resources = LocalResources.current
    val saveOrExplain = { changed: FrameSources ->
        viewModel.saveSources(changed)?.let { resources.getString(it.textId()) }
    }

    GroupTitle(stringResource(R.string.place_title))
    PlaceSection(sources.weatherPlace)

    GroupTitle(stringResource(R.string.birthdays_title))
    if (sources.birthdayIcsUrl == null) {
        val count by viewModel.birthdayCount.collectAsStateWithLifecycle(initialValue = null)
        InfoRow(stringResource(R.string.birthdays_source), birthdayText(count, state.account))
    }
    TextRow(
        title = stringResource(R.string.sources_birthdays),
        value = sources.birthdayIcsUrl.orEmpty(),
        hint = stringResource(R.string.sources_birthdays_hint),
        keyboardType = KeyboardType.Uri,
    ) { text -> saveOrExplain(sources.copy(birthdayIcsUrl = text.trim().ifEmpty { null })) }

    GroupTitle(stringResource(CoreR.string.quotes_title))
    TextRow(
        title = stringResource(R.string.sources_quotes),
        value = sources.quotesSource.orEmpty(),
        hint = stringResource(R.string.sources_quotes_hint),
        keyboardType = KeyboardType.Uri,
    ) { text ->
        val source = text.trim().ifEmpty { null }?.let { ConfigValidator.normalizeSource(it).orEmpty() }
        saveOrExplain(sources.copy(quotesSource = source))
    }
}

@Composable
private fun birthdayText(count: Int?, account: CredentialState): String {
    if (count == null || count > 0) {
        return pluralStringResource(R.plurals.birthdays_found, count ?: 0, count ?: 0)
    }
    val user = (account as? CredentialState.Present)?.credentials?.user.orEmpty()
    return stringResource(R.string.birthdays_none, user)
}

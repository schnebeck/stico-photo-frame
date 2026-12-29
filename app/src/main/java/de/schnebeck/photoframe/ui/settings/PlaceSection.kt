// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.ui.common.containerFactory
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import de.schnebeck.photoframe.ui.settings.rows.InfoRow
import de.schnebeck.photoframe.ui.settings.rows.SettingsColumnSpacing
import de.schnebeck.photoframe.ui.settings.rows.SettingsRowPadding

/** Choice of the place for the weather: by name, by the location service, or none. */
@Composable
fun PlaceSection(place: WeatherPlace?) {
    val viewModel = viewModel<PlaceViewModel>(
        factory = containerFactory {
            PlaceViewModel(it.placeFinder, it.texts, it.deviceLocation, it.settings, it.scheduler)
        },
    )
    val search by viewModel.search.collectAsStateWithLifecycle()

    InfoRow(stringResource(R.string.place_current), placeText(place))
    SearchField(viewModel::onSearch)
    SearchResult(search, viewModel::onChoose)
    DevicePositionRow(viewModel::onUseDevicePosition)
    if (place != null) {
        ActionRow(stringResource(R.string.place_remove)) { viewModel.onChoose(null) }
    }
}

@Composable
private fun placeText(place: WeatherPlace?): String = when {
    place == null -> stringResource(R.string.place_none)
    place.isDevicePosition -> stringResource(R.string.place_device)
    place.region.isEmpty() -> place.name
    else -> stringResource(R.string.place_with_region, place.name, place.region)
}

@Composable
private fun SearchField(onSearch: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val start = {
        focus.clearFocus()
        onSearch(text)
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = SettingsRowPadding),
        horizontalArrangement = Arrangement.spacedBy(SettingsColumnSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.place_search)) },
            supportingText = { Text(stringResource(R.string.place_search_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { start() }),
        )
        TextButton(onClick = start, enabled = text.isNotBlank()) {
            Text(stringResource(R.string.place_search_start))
        }
    }
}

@Composable
private fun SearchResult(search: PlaceSearch, onChoose: (WeatherPlace) -> Unit) {
    when (search) {
        PlaceSearch.Idle -> Unit
        PlaceSearch.Running -> Text(stringResource(R.string.place_searching))
        is PlaceSearch.Failed ->
            Text(stringResource(search.reason.textId()), color = MaterialTheme.colorScheme.error)
        is PlaceSearch.Found -> search.places.forEach { place ->
            ActionRow(title = place.name, hint = place.region) { onChoose(place) }
        }
    }
}

/** Asks for the permission first; an earlier refusal is explained by the view model. */
@Composable
private fun DevicePositionRow(onUse: (isAllowed: Boolean) -> Unit) {
    val context = LocalContext.current
    val permission = Manifest.permission.ACCESS_COARSE_LOCATION
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onUse)
    ActionRow(
        title = stringResource(R.string.place_use_device),
        hint = stringResource(R.string.place_use_device_hint),
    ) {
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            onUse(true)
        } else {
            launcher.launch(permission)
        }
    }
}

@StringRes
private fun PlaceProblem.textId(): Int = when (this) {
    PlaceProblem.NOTHING_FOUND -> R.string.place_nothing_found
    PlaceProblem.NO_ANSWER -> R.string.place_no_answer
    PlaceProblem.NO_POSITION -> R.string.place_no_position
    PlaceProblem.NOT_ALLOWED -> R.string.place_not_allowed
}

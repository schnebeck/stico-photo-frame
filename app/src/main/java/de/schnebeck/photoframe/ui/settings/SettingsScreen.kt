// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.ui.about.FrameAboutRows
import de.schnebeck.photoframe.ui.common.containerFactory
import de.schnebeck.photoframe.ui.demo.DemoOccasion
import de.schnebeck.photoframe.ui.demo.DemoScreen
import de.schnebeck.photoframe.ui.settings.clients.ClientsPage

private val WideLayoutWidth = 840.dp
private val MenuWidth = 260.dp
private val ContentMaxWidth = 720.dp
private val ContentPadding = 28.dp
private val RowSpacing = 6.dp
private val MenuItemPadding = 16.dp
private val MenuItemShape = RoundedCornerShape(14.dp)

private enum class SettingsPage(@StringRes val title: Int) {
    CONNECTION(R.string.settings_connection),
    CLIENTS(R.string.settings_clients),
    SLIDESHOW(R.string.settings_slideshow),
    APPEARANCE(R.string.settings_appearance),
    OVERLAYS(R.string.settings_overlays),
    SOURCES(R.string.settings_sources),
    STANDBY(R.string.settings_standby),
    DEVICE(R.string.settings_device),
    ABOUT(R.string.settings_about),
}

/** Settings with a menu at the side, or with tabs above on narrow displays. */
@Composable
fun SettingsScreen(onClose: () -> Unit, onSetup: () -> Unit) {
    val viewModel = viewModel<SettingsViewModel>(
        factory = containerFactory {
            SettingsViewModel(
                it.account, it.settings, it.scheduler, it.lightSensor, it.night,
                it.credentials, it.photos, it.marks, it.sync, it.info,
            )
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(SettingsPage.CONNECTION) }
    var isDemo by rememberSaveable { mutableStateOf(false) }
    val base = state?.settings
    if (isDemo && base != null) {
        DemoScreen(DemoOccasion.SETTINGS, base, onClose = { isDemo = false })
        return
    }
    BackHandler(onBack = onClose)

    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding(),
    ) {
        val content: @Composable (Modifier) -> Unit = { modifier ->
            state?.let { PageContent(page, it, viewModel, onSetup, onDemo = { isDemo = true }, modifier) }
        }
        if (maxWidth >= WideLayoutWidth) {
            Row(Modifier.fillMaxSize()) {
                SideMenu(page, onSelect = { page = it }, onClose)
                content(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                TitleRow(onClose)
                TabMenu(page, onSelect = { page = it })
                content(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TitleRow(onClose: () -> Unit) {
    Row(Modifier.padding(RowSpacing), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(painterResource(CoreR.drawable.ic_back), stringResource(R.string.action_back))
        }
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun SideMenu(selected: SettingsPage, onSelect: (SettingsPage) -> Unit, onClose: () -> Unit) {
    Column(
        Modifier
            .width(MenuWidth)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .verticalScroll(rememberScrollState())
            .padding(RowSpacing * 2),
        verticalArrangement = Arrangement.spacedBy(RowSpacing),
    ) {
        TitleRow(onClose)
        SettingsPage.entries.forEach { page ->
            val isSelected = page == selected
            val colors = MaterialTheme.colorScheme
            Text(
                text = stringResource(page.title),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MenuItemShape)
                    .background(if (isSelected) colors.primaryContainer else Color.Transparent)
                    .clickable { onSelect(page) }
                    .padding(MenuItemPadding),
                color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun TabMenu(selected: SettingsPage, onSelect: (SettingsPage) -> Unit) {
    PrimaryScrollableTabRow(selectedTabIndex = selected.ordinal) {
        SettingsPage.entries.forEach { page ->
            Tab(
                selected = page == selected,
                onClick = { onSelect(page) },
                text = { Text(stringResource(page.title)) },
            )
        }
    }
}

@Composable
private fun PageContent(
    page: SettingsPage,
    state: SettingsState,
    viewModel: SettingsViewModel,
    onSetup: () -> Unit,
    onDemo: () -> Unit,
    modifier: Modifier,
) {
    key(page) {
        Box(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).padding(ContentPadding),
                verticalArrangement = Arrangement.spacedBy(RowSpacing),
            ) {
                when (page) {
                    SettingsPage.CONNECTION -> ConnectionPage(state, viewModel, onSetup)
                    SettingsPage.CLIENTS -> ClientsPage()
                    SettingsPage.SLIDESHOW -> {
                        SlideshowPage(
                            state.settings, viewModel::update, viewModel::updateAndLoad, viewModel::updateAndSync,
                        )
                        MarksSection(state.settings.slideshow, viewModel)
                    }
                    SettingsPage.APPEARANCE -> AppearancePage(state.settings, viewModel::update)
                    SettingsPage.OVERLAYS -> OverlaysPage(state.settings, viewModel::update)
                    SettingsPage.SOURCES -> SourcesPage(state, viewModel)
                    SettingsPage.STANDBY -> {
                        val lux by viewModel.lux.collectAsStateWithLifecycle(initialValue = null)
                        val canSwitchOff = viewModel.canSwitchOff
                        StandbyPage(state.settings, viewModel::update, viewModel.hasLightSensor, canSwitchOff, lux) {
                            AlarmPermissionRow()
                        }
                    }
                    SettingsPage.DEVICE -> DevicePage(state.settings, viewModel::update, onDemo)
                    SettingsPage.ABOUT -> FrameAboutRows()
                }
            }
        }
    }
}

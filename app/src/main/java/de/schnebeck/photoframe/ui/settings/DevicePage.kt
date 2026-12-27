// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.schnebeck.photoframe.BuildConfig
import de.schnebeck.photoframe.PhotoFrameApp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.system.KioskController
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import de.schnebeck.photoframe.ui.settings.rows.InfoRow
import de.schnebeck.photoframe.ui.settings.rows.SwitchRow

/** Demo and the role of the device: foreground, home screen, autostart and the way to the system settings. */
@Composable
fun DevicePage(settings: FrameSettings, update: SettingsUpdate, onDemo: () -> Unit) {
    val activity = LocalActivity.current ?: return
    val kiosk = remember(activity) { (activity.application as PhotoFrameApp).container.kiosk }
    var needsPermission by remember { mutableStateOf(kiosk.needsStartPermission) }
    var isHomeOffered by remember { mutableStateOf(kiosk.isHomeOffered) }
    // The user may come back from a system page that has changed the permission
    LifecycleResumeEffect(kiosk) {
        needsPermission = kiosk.needsStartPermission
        onPauseOrDispose { }
    }

    ActionRow(
        title = stringResource(R.string.demo_title),
        hint = stringResource(R.string.demo_hint),
        onClick = onDemo,
    )
    SwitchRow(
        title = stringResource(R.string.device_keep_in_front),
        hint = stringResource(R.string.device_keep_in_front_hint),
        isChecked = settings.keepInFront,
    ) { isOn -> update { it.copy(keepInFront = isOn) } }
    SwitchRow(
        title = stringResource(R.string.device_autostart),
        hint = stringResource(R.string.device_autostart_hint),
        isChecked = settings.autostart,
    ) { isOn -> update { it.copy(autostart = isOn) } }
    if (needsPermission && (settings.autostart || settings.keepInFront)) {
        ActionRow(
            title = stringResource(R.string.device_permission),
            hint = stringResource(R.string.device_permission_hint),
        ) { kiosk.openStartPermission(activity) }
    }
    SwitchRow(
        title = stringResource(R.string.device_home),
        hint = stringResource(R.string.device_home_hint),
        isChecked = isHomeOffered,
    ) { isOn ->
        kiosk.isHomeOffered = isOn
        isHomeOffered = isOn
        if (isOn) {
            kiosk.openHomeSettings(activity)
        }
    }
    OwnerRows(kiosk)

    GroupTitle(stringResource(R.string.device_system))
    ActionRow(
        title = stringResource(R.string.device_settings),
        hint = stringResource(R.string.device_settings_hint),
    ) { kiosk.openDeviceSettings(activity) }
    InfoRow(
        stringResource(R.string.device_about),
        stringResource(R.string.device_about_value, BuildConfig.VERSION_NAME),
    )
}

/** State of the complete lock, which only the owner of the device has. */
@Composable
private fun OwnerRows(kiosk: KioskController) {
    val activity = LocalActivity.current ?: return
    var changes by remember { mutableIntStateOf(0) }
    val isOwner = remember(changes) { kiosk.isDeviceOwner }
    if (isOwner) {
        ActionRow(
            title = stringResource(R.string.device_release),
            hint = stringResource(R.string.device_release_hint),
        ) {
            kiosk.releaseDevice(activity)
            changes++
        }
    } else {
        InfoRow(stringResource(R.string.device_lock), stringResource(R.string.device_lock_hint))
    }
}

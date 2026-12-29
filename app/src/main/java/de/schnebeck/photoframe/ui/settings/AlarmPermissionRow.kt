// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.schnebeck.photoframe.PhotoFrameApp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.ui.settings.rows.ActionRow

/** Leads to the permission for a punctual morning, as long as it is missing. */
@Composable
fun AlarmPermissionRow() {
    val activity = LocalActivity.current ?: return
    val kiosk = remember(activity) { (activity.application as PhotoFrameApp).container.kiosk }
    var needsPermission by remember { mutableStateOf(kiosk.needsAlarmPermission) }
    // The user may come back from the system page that has changed the permission
    LifecycleResumeEffect(kiosk) {
        needsPermission = kiosk.needsAlarmPermission
        onPauseOrDispose { }
    }
    if (needsPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ActionRow(
            title = stringResource(R.string.night_alarm_permission),
            hint = stringResource(R.string.night_alarm_permission_hint),
        ) { kiosk.openAlarmPermission(activity) }
    }
}

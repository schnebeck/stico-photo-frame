// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.data.sync.SyncStatus
import de.schnebeck.photoframe.ui.onboarding.textId

/** One sentence on the running or the last sync, or null if there is nothing to report. */
@Composable
fun syncSummary(status: SyncStatus): String? {
    val progress = status.progress
    val report = status.lastReport
    return when {
        status.isRunning && progress != null -> stringResource(
            R.string.sync_progress,
            progress.done + 1,
            progress.total,
            folderName(progress.folder),
        )
        status.isRunning -> stringResource(R.string.sync_running)
        report == null -> null
        report.isStorageFull -> stringResource(R.string.sync_storage_full)
        report.folderErrors.isNotEmpty() -> {
            val (folder, error) = report.folderErrors.entries.first()
            stringResource(error.textId(), folder)
        }
        report.failed > 0 -> pluralStringResource(R.plurals.sync_failed, report.failed, report.failed)
        report.shortened.isNotEmpty() -> stringResource(R.string.sync_shortened, folderName(report.shortened.first()))
        else -> stringResource(R.string.sync_done)
    }
}

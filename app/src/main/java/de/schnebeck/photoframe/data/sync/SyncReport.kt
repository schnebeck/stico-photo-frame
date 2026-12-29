// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.domain.config.ConnectionError

data class SyncProgress(
    val folder: String,
    val done: Int,
    val total: Int,
)

/** Result of one sync over all folders. */
data class SyncReport(
    val downloaded: Int,
    val removed: Int,
    val failed: Int,
    val isStorageFull: Boolean,
    val folderErrors: Map<String, ConnectionError>,
    /** Folders whose older photos stay in the cloud, because the device has no room for them. */
    val shortened: Set<String> = emptySet(),
) {
    val isSuccess: Boolean
        get() = failed == 0 && !isStorageFull && folderErrors.isEmpty()

    /** Whether trying again soon can help, as opposed to a wrong password. */
    val isWorthRetrying: Boolean
        get() = failed > 0 || folderErrors.values.any { it == ConnectionError.UNREACHABLE }

    class Builder {
        var downloaded = 0
        var removed = 0
        var failed = 0
        var isStorageFull = false
        val folderErrors = LinkedHashMap<String, ConnectionError>()
        val shortened = LinkedHashSet<String>()

        fun build() =
            SyncReport(downloaded, removed, failed, isStorageFull, folderErrors.toMap(), shortened.toSet())
    }
}

/** What the sync is doing right now and how the last one ended. */
data class SyncStatus(
    val isRunning: Boolean = false,
    val progress: SyncProgress? = null,
    val lastReport: SyncReport? = null,
)

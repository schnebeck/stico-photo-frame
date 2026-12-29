// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

/** What a sync brings to the device. */
data class SyncPlan(
    val folders: List<String>,
    /** Those of the [folders] whose subfolders count as well. */
    val deep: Set<String> = emptySet(),
    /** Those of the [folders] that give only their latest photos up to a fixed number. */
    val limited: Set<String> = emptySet(),
    val withVideos: Boolean = true,
    /** Places of the photos with a heart. They stay even if a large folder needs their room. */
    val kept: Set<String> = emptySet(),
)

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.io.File

/** Picture of the day with everything its licence asks to be named. */
data class DayPicture(
    val file: File,
    val title: String?,
    /** Artist, licence and collection. */
    val credits: List<String>,
)

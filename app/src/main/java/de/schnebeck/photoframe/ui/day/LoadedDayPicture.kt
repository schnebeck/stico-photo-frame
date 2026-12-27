// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.day

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import de.schnebeck.photoframe.domain.info.DayPicture

/** The picture of the day, decoded in the size of the display. */
@Immutable
class LoadedDayPicture(
    val about: DayPicture,
    val image: ImageBitmap,
    val backdrop: ImageBitmap?,
    val fillsDisplay: Boolean,
)

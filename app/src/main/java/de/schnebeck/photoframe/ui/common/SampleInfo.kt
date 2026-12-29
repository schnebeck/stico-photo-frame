// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.runtime.staticCompositionLocalOf
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.domain.notes.FrameNote

/** Invented information for a demonstration of the frame; [notes] are those that have been read. */
class SampleInfo(val info: FrameInfo, val place: WeatherPlace, val notes: List<FrameNote>)

/** Replaces the real information for everything below it; null while the frame shows the real one. */
val LocalSampleInfo = staticCompositionLocalOf<SampleInfo?> { null }

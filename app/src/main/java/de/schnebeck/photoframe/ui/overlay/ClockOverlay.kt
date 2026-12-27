// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.ui.common.LocalFrameTouch
import de.schnebeck.photoframe.ui.common.opens
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.timeText
import java.time.LocalDateTime

/** The time with the date below it. */
@Composable
fun ClockOverlay(now: LocalDateTime, style: OverlayStyle, modifier: Modifier = Modifier) {
    val formats = rememberClockFormats()
    val touch = LocalFrameTouch.current
    Column(
        modifier.opens(stringResource(R.string.touch_overview), touch::showOverview),
        verticalArrangement = Arrangement.Center,
    ) {
        OverlayText(timeText(now), style.primary)
        OverlayText(formats.dateText(now), style.secondary)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.slideshow.RoundPlace

/** Number of the photo in its round, in small letters. */
@Composable
fun CounterOverlay(place: RoundPlace, style: OverlayStyle, modifier: Modifier = Modifier) {
    OverlayText(stringResource(R.string.overlay_counter_text, place.number, place.count), style.counter, modifier)
}

/** Leaves an element out if its line and the [gap] to its neighbours need more than the given width. */
fun Modifier.onlyWhereItFits(gap: Dp): Modifier = layout { measurable, constraints ->
    val needed = measurable.maxIntrinsicWidth(constraints.maxHeight) + 2 * gap.roundToPx()
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        if (needed <= constraints.maxWidth) {
            placeable.place(0, 0)
        }
    }
}

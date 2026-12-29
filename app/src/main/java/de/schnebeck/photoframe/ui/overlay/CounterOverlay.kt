// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.slideshow.RoundPlace

/** The narrow space that does not break a line. */
private const val NARROW_SPACE = '\u202F'

/** Roboto draws the narrow space as wide as any other one, so its size makes it narrow. */
private val narrow = SpanStyle(fontSize = 0.6.em)

/** Number of the photo in its round, in small letters. */
@Composable
fun CounterOverlay(place: RoundPlace, style: OverlayStyle, modifier: Modifier = Modifier) {
    Text(
        text = withNarrowSpaces(stringResource(R.string.overlay_counter_text, place.number, place.count)),
        modifier = modifier,
        style = style.counter,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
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

internal fun withNarrowSpaces(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    text.indices.filter { text[it] == NARROW_SPACE }.forEach { addStyle(narrow, it, it + 1) }
}

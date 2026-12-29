// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.common.swipes
import de.schnebeck.photoframe.ui.pages.PageStyle
import de.schnebeck.photoframe.ui.pages.SwipeZone
import java.time.LocalDateTime

/** Notes that can be seen below the top one. */
private const val SHOWN_BELOW = 2

/** How far a note leaves the stack, in its own widths, and how much it tilts on the way. */
private const val WAY_OUT = 1.1f
private const val TILT_OUT = -9f

/** The next note can be read as soon as the one above it has done this part of its way. */
private const val WRITING_SEEN = 0.3f

/** No note sticks quite straight. */
private val tilts = listOf(-1.1f, 0.9f, -0.5f, 1.3f, -0.8f)

/**
 * The [notes] of a day as sticky notes on top of each other. A swipe or a tap takes the top one off and
 * puts it below the others. A single note has nothing to leaf through.
 */
@Composable
fun NoteStack(notes: List<FrameNote>, now: LocalDateTime, style: PageStyle, zone: SwipeZone, modifier: Modifier) {
    val turn = rememberNoteTurn(notes.map { it.key }, notes.size)
    val hasSeveral = notes.size > 1
    val leafing = if (hasSeveral) {
        zone.part.swipes { turn.play(it) }.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClickLabel = stringResource(R.string.note_next),
        ) { turn.play(Swipe.FORWARD) }
    } else {
        Modifier
    }
    Column(modifier.then(leafing), verticalArrangement = Arrangement.spacedBy(style.gap)) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val overhang = if (hasSeveral) style.gap * SHOWN_BELOW else style.gap / 2
            val sheets = rememberNoteSheets(style, maxWidth - overhang, maxHeight - overhang)
            Slips(notes, turn, sheets, now, style, overhang)
        }
        if (hasSeveral) {
            Text(
                text = stringResource(R.string.note_position, turn.target + 1, notes.size),
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = style.tileHint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Slips(
    notes: List<FrameNote>,
    turn: NoteTurn,
    sheets: NoteSheets,
    now: LocalDateTime,
    style: PageStyle,
    overhang: Dp,
) {
    // The deepest slip only comes into sight while the top one leaves
    val deepest = minOf(notes.size - 1, SHOWN_BELOW) + 1
    val shown = if (notes.size > 1) (deepest downTo 0) else (0..0)
    shown.forEach { place ->
        val index = (turn.first + place) % notes.size
        val note = notes[index]
        val step = style.gap
        val layer = Modifier.graphicsLayer {
            val lift = turn.lift.value
            val depth = if (place == 0) 0f else place - lift
            translationX = depth * step.toPx() - if (place == 0) lift * WAY_OUT * size.width else 0f
            translationY = depth * step.toPx()
            rotationZ = tilts[index % tilts.size] + if (place == 0) lift * TILT_OUT else 0f
            alpha = when (place) {
                0 -> 1f - lift
                deepest -> lift
                else -> 1f
            }
        }
        Box(Modifier.fillMaxSize().padding(end = overhang, bottom = overhang).then(layer)) {
            val letters = remember(note, sheets) { sheets.lettersFor(listOf(note)) }
            NoteSlip(note, letters, now, style, Modifier.fillMaxSize(), isLoose = true, Modifier.writingAt(place, turn))
        }
    }
}

/** Of the lower slips only blank paper peeks out, and nobody has them read aloud. */
private fun Modifier.writingAt(place: Int, turn: NoteTurn): Modifier = when (place) {
    0 -> this
    1 -> clearAndSetSemantics {}.graphicsLayer { alpha = (turn.lift.value / WRITING_SEEN).coerceAtMost(1f) }
    else -> clearAndSetSemantics {}.graphicsLayer { alpha = 0f }
}

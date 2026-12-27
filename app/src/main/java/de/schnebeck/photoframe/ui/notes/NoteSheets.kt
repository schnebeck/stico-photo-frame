// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.domain.notes.SheetDivider
import de.schnebeck.photoframe.ui.common.fittingStyle
import de.schnebeck.photoframe.ui.common.heightOf
import de.schnebeck.photoframe.ui.common.lineHeightOf
import de.schnebeck.photoframe.ui.pages.PageStyle
import java.time.LocalDateTime

/** Finds out how many notes fit on a sheet of a certain size and how large their letters can be. */
class NoteSheets(
    private val measurer: TextMeasurer,
    private val density: Density,
    private val style: PageStyle,
    width: Dp,
    height: Dp,
) {
    private val limit = with(density) { height.roundToPx() }
    private val gap = with(density) { style.gap.roundToPx() }
    private val margin = with(density) { (style.slipPadding * 2).roundToPx() }
    private val headerHeight = measurer.lineHeightOf(style.tileHint)
    private val textWidth = with(density) { width.roundToPx() } - margin

    /** Notes that are on display together. Each sheet is as full as comfortable letters allow. */
    fun divide(notes: List<FrameNote>): List<List<FrameNote>> {
        val counts = SheetDivider.divide(notes.map { heightOf(it, style.comfortableNote) }, gap, limit)
        val starts = counts.runningFold(0, Int::plus)
        return counts.mapIndexed { sheet, count -> notes.subList(starts[sheet], starts[sheet] + count) }
    }

    /** The largest letters with which all [notes] fit on one sheet. */
    fun lettersFor(notes: List<FrameNote>): TextStyle = fittingStyle(style.notes, limit) { letters ->
        notes.sumOf { heightOf(it, letters) } + gap * (notes.size - 1)
    }

    private fun heightOf(note: FrameNote, letters: TextStyle): Int =
        margin + headerHeight + measurer.heightOf(note.text, letters, textWidth)
}

@Composable
fun rememberNoteSheets(style: PageStyle, width: Dp, height: Dp): NoteSheets {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, density, style, width, height) { NoteSheets(measurer, density, style, width, height) }
}

/** The notes of one sheet below each other. */
@Composable
fun NoteSheet(notes: List<FrameNote>, sheets: NoteSheets, now: LocalDateTime, style: PageStyle) {
    val letters = remember(notes, sheets) { sheets.lettersFor(notes) }
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(style.gap, Alignment.CenterVertically),
    ) {
        notes.forEach { NoteSlip(it, letters, now, style) }
    }
}

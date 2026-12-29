// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.common.momentText
import de.schnebeck.photoframe.ui.pages.PageStyle
import java.time.LocalDateTime

/** Yellow paper; the texts have a contrast of at least 7 to 1 on it. */
object SlipColors {
    val Paper = Color(0xFFF8E58C)
    val Fold = Color(0xFFD9C05A)
    val Text = Color(0xFF2B2622)
    val Muted = Color(0xFF463E37)
}

/**
 * One note as a slip of paper: who has sent it, when it has arrived, and the text. A loose slip casts a
 * shadow on what lies below it. [writing] applies to everything that is written on the paper.
 */
@Composable
fun NoteSlip(
    note: FrameNote,
    letters: TextStyle,
    now: LocalDateTime,
    style: PageStyle,
    modifier: Modifier = Modifier,
    isLoose: Boolean = false,
    writing: Modifier = Modifier,
) {
    val shape = remember(style) { SlipShape(style.slipPadding) }
    val ground = if (isLoose) modifier.shadow(style.slipHeight, shape) else modifier
    Column(
        ground
            .fillMaxWidth()
            .slip(corner = style.slipPadding)
            .padding(style.slipPadding),
    ) {
        Row(writing.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
            Text(
                text = note.sender,
                modifier = Modifier.weight(1f).alignByBaseline(),
                style = style.tileHint.copy(color = SlipColors.Text, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = momentText(note.receivedAt, now),
                modifier = Modifier.alignByBaseline(),
                style = style.tileHint.copy(color = SlipColors.Muted),
                maxLines = 1,
            )
        }
        Text(note.text, writing, style = letters.copy(color = SlipColors.Text))
    }
}

/** Sheet without the corner at the lower right. */
private class SlipShape(private val corner: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(sheet(size, with(density) { corner.toPx() }))
}

private fun sheet(size: Size, fold: Float) = Path().apply {
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - fold)
    lineTo(size.width - fold, size.height)
    lineTo(0f, size.height)
    close()
}

/** Paper with a corner folded over. */
private fun Modifier.slip(corner: Dp): Modifier = drawBehind {
    val fold = corner.toPx()
    val flap = Path().apply {
        moveTo(size.width, size.height - fold)
        lineTo(size.width - fold, size.height - fold)
        lineTo(size.width - fold, size.height)
        close()
    }
    drawPath(sheet(size, fold), SlipColors.Paper)
    drawPath(flap, SlipColors.Fold)
}

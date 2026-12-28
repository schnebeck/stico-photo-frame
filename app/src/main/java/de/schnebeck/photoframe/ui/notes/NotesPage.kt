// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.common.swipes
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PageStyle
import java.time.LocalDateTime

/**
 * Unread notes, the oldest ones first. The page stays until a tap confirms the notes on it; those
 * that did not fit come next.
 */
@Composable
fun NotesPage(
    unread: List<FrameNote>,
    now: LocalDateTime,
    colors: PageColors,
    isAwake: Boolean,
    onConfirm: (Set<String>) -> Unit,
) {
    // The last notes stay on display while the page fades out
    var notes by remember { mutableStateOf(unread) }
    if (unread.isNotEmpty() && unread != notes) {
        notes = unread
    }
    var following by remember { mutableIntStateOf(0) }
    val reader = remember { NoteReader() }
    val confirm = Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClickLabel = stringResource(R.string.notes_confirm),
    ) { reader.confirmed().takeIf { it.isNotEmpty() }?.let(onConfirm) }
    // Whoever swipes wants to leaf and has not read anything yet
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.ground).swipes { }.then(confirm)) {
        val style = remember(maxWidth, maxHeight, colors) {
            PageStyle.of(maxWidth, maxHeight, colors, isPicture = true)
        }
        Column(
            Modifier.fillMaxSize().padding(style.padding),
            verticalArrangement = Arrangement.spacedBy(style.gap),
        ) {
            Text(pluralStringResource(R.plurals.notes_title, notes.size, notes.size), style = style.title, maxLines = 1)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val sheets = rememberNoteSheets(style, maxWidth, maxHeight)
                val sheet = remember(notes, sheets) { sheets.divide(notes).firstOrNull().orEmpty() }
                Crossfade(sheet, label = "sheet") { NoteSheet(it, sheets, now, style) }
                SideEffect {
                    reader.onShown(if (isAwake) sheet.map { it.key }.toSet() else emptySet())
                    following = notes.size - sheet.size
                }
            }
            Text(
                text = hintFor(following),
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = style.tileHint.copy(color = colors.muted, textAlign = TextAlign.Center),
            )
        }
    }
}

/** What a tap does, and how many notes come after it. */
@Composable
private fun hintFor(following: Int): String = if (following == 0) {
    stringResource(R.string.notes_hint)
} else {
    pluralStringResource(R.plurals.notes_hint_following, following, following)
}

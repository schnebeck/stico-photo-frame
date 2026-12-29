// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.common.momentText
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PageLayout
import java.time.LocalDateTime

/** A note that has been read, once more on request of its sender. The line below it says that it is known. */
@Composable
fun RepeatedNotePage(note: FrameNote, now: LocalDateTime, colors: PageColors, onClose: () -> Unit) {
    PageLayout(colors, onClose, buttons = {}) { style ->
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(style.gap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                NoteSheet(listOf(note), rememberNoteSheets(style, maxWidth, maxHeight), now, style)
            }
            note.readAt?.let {
                Text(stringResource(R.string.note_read_at, momentText(it, now)), style = style.tileHint, maxLines = 1)
            }
        }
    }
}

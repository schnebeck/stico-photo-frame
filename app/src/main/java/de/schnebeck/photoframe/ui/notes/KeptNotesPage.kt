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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.common.beside
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PageLayout
import de.schnebeck.photoframe.ui.pages.PagedTitle
import de.schnebeck.photoframe.ui.pages.PagingButton
import java.time.LocalDateTime

/** Notes that have been read, the latest first, for those who want to look something up. */
@Composable
fun KeptNotesPage(notes: List<FrameNote>, now: LocalDateTime, colors: PageColors, onClose: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(1) }
    PageLayout(
        colors = colors,
        onClose = onClose,
        buttons = { style ->
            PagingButton(R.string.page_previous, page > 0, style) { page-- }
            PagingButton(R.string.page_next, page < pageCount - 1, style) { page++ }
        },
        onSwipe = { swipe -> (0 until pageCount).toList().beside(page, swipe)?.also { page = it } != null },
    ) { style ->
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap)) {
            PagedTitle(R.string.notes_kept_title, page, pageCount, style)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val sheets = rememberNoteSheets(style, maxWidth, maxHeight)
                val pages = remember(notes, sheets) { sheets.divide(notes) }
                LaunchedEffect(pages) { pageCount = pages.size.coerceAtLeast(1) }
                pages.getOrNull(page.coerceAtMost(pages.lastIndex))?.let { NoteSheet(it, sheets, now, style) }
            }
        }
    }
}

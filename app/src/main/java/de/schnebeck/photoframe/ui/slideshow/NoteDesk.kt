// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.pages.FramePage
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Brings unread notes to the display as soon as no page is open, and takes them down when somebody
 * has confirmed the last one.
 */
class NoteDesk(
    private val scope: CoroutineScope,
    private val notes: NoteRepository,
    private val pages: PageDirector,
    /** Time that belongs to the photo on display before the notes cover it. */
    photoTime: Flow<Duration>,
) {
    val unread: StateFlow<List<FrameNote>> = notes.unread.stateIn(scope, SharingStarted.Eagerly, emptyList())
    val kept: StateFlow<List<FrameNote>> = notes.read.stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        scope.launch {
            val hasUnread = unread.map { it.isNotEmpty() }.distinctUntilChanged()
            combine(hasUnread, pages.page, photoTime, ::Triple).collectLatest { (isWaiting, open, time) ->
                if (isWaiting && open == null) {
                    delay(time)
                    pages.open(FramePage.Notes)
                } else if (!isWaiting && open?.page == FramePage.Notes) {
                    pages.close()
                }
            }
        }
    }

    /** A page that has come by itself makes way; one that somebody has opened stays until it closes. */
    fun onArrival() {
        if (pages.page.value?.isAutomatic == true) {
            pages.close()
        }
    }

    /** Returns false if the note is gone. One that nobody has confirmed comes to the display anyway. */
    fun repeat(key: String): Boolean {
        if (unread.value.any { it.key == key }) {
            onArrival()
            return true
        }
        val note = kept.value.firstOrNull { it.key == key } ?: return false
        pages.present(FramePage.RepeatedNote(note))
        return true
    }

    fun confirm(keys: Set<String>) {
        scope.launch { notes.confirm(keys) }
    }
}

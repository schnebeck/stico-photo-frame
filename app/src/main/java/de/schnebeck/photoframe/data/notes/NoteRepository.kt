// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.notes

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.schnebeck.photoframe.data.link.ClientStore
import de.schnebeck.photoframe.data.link.LinkConfig
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.domain.notes.NoteBook
import de.schnebeck.photoframe.domain.notes.StoredNote
import de.schnebeck.photoframe.link.LinkJson
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Keeps the notes on the device, so that a restart does not lose one before it has been read. */
class NoteRepository(private val store: DataStore<Preferences>, private val clients: ClientStore) {
    val book: Flow<NoteBook> = store.data.map { decode(it[KEY]) }.distinctUntilChanged()

    /** Notes nobody has confirmed, the oldest first. Those of excluded clients do not appear. */
    val unread: Flow<List<FrameNote>> = named(NoteBook::unread)

    /** Confirmed notes, the latest first. */
    val read: Flow<List<FrameNote>> = named(NoteBook::read)

    /** Returns false if too many notes of this client are still unread. */
    suspend fun add(note: StoredNote): Boolean {
        var isTaken = true
        change { book ->
            isTaken = !book.isFullFor(note.client)
            if (isTaken) book.with(note) else book
        }
        return isTaken
    }

    suspend fun confirm(keys: Set<String>, now: Instant = Instant.now()) =
        change(now) { it.confirm(keys, now) }

    suspend fun clear() {
        store.edit { it.remove(KEY) }
    }

    private suspend fun change(now: Instant = Instant.now(), edit: (NoteBook) -> NoteBook) {
        val active = clients.current().active.map { it.id }.toSet()
        store.edit {
            it[KEY] = LinkJson.encode(NoteBook.serializer(), edit(decode(it[KEY])).tidy(active, now))
        }
    }

    private fun named(choose: (NoteBook) -> List<StoredNote>): Flow<List<FrameNote>> =
        combine(book, clients.config) { book, config -> choose(book).mapNotNull { it.namedBy(config) } }
            .distinctUntilChanged()

    private fun StoredNote.namedBy(config: LinkConfig): FrameNote? = config.active
        .firstOrNull { it.id == client }
        ?.let { FrameNote(key, it.name, text, Instant.ofEpochSecond(receivedAt), readAt?.let(Instant::ofEpochSecond)) }

    private fun decode(text: String?): NoteBook =
        text?.let { LinkJson.decode(NoteBook.serializer(), it) } ?: NoteBook()

    private companion object {
        val KEY = stringPreferencesKey("notes")
    }
}

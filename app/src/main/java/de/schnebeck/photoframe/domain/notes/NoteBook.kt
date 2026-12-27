// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.notes

import de.schnebeck.photoframe.link.NoteState
import de.schnebeck.photoframe.link.NoteText
import java.time.Instant
import kotlinx.serialization.Serializable

/** Read notes of one client that stay on the device. */
private const val KEPT_READ = 20

/** A note as the frame keeps it. */
@Serializable
data class StoredNote(
    /** Chosen by the client, so only unique together with [client]. */
    val id: String,
    val client: String,
    val text: String,
    /** Arrival in the cloud in seconds since 1970. */
    val receivedAt: Long,
    /** Null until somebody has confirmed the note. */
    val readAt: Long? = null,
) {
    val key: String
        get() = "$client/$id"
}

/** A note on display. */
data class FrameNote(val key: String, val sender: String, val text: String, val receivedAt: Instant)

/** All notes of the clients. Read ones stay for a while, for those who want to look something up. */
@Serializable
data class NoteBook(val notes: List<StoredNote> = emptyList()) {
    /** In the order in which they have arrived. */
    val unread: List<StoredNote>
        get() = notes.filter { it.readAt == null }.sortedBy { it.receivedAt }

    /** The latest first. */
    val read: List<StoredNote>
        get() = notes.filter { it.readAt != null }.sortedByDescending { it.receivedAt }

    fun isFullFor(client: String): Boolean = unread.count { it.client == client } >= NoteText.MAX_UNREAD

    /** A command that comes twice leaves one note only. */
    fun with(note: StoredNote): NoteBook =
        if (notes.any { it.key == note.key }) this else copy(notes = notes + note)

    fun confirm(keys: Set<String>, now: Instant): NoteBook = copy(
        notes = notes.map { if (it.key in keys && it.readAt == null) it.copy(readAt = now.epochSecond) else it },
    )

    /** Drops the notes of clients that are gone and the oldest ones of those that have been read. */
    fun tidy(clients: Set<String>): NoteBook {
        val kept = read.filter { it.client in clients }.groupBy { it.client }.values.flatMap { it.take(KEPT_READ) }
        return NoteBook(unread.filter { it.client in clients } + kept)
    }

    /** What the frame tells [client] about its notes, the latest first. */
    fun statesFor(client: String): List<NoteState> = notes.filter { it.client == client }
        .sortedByDescending { it.receivedAt }
        .map { NoteState(it.id, it.text, it.receivedAt, it.readAt) }
}

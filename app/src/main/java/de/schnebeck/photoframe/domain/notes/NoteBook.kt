// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.notes

import de.schnebeck.photoframe.link.NoteState
import de.schnebeck.photoframe.link.NoteText
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

/** Read notes stay for a year, so that the calendar can still show them. */
private const val KEPT_DAYS = 366L

/** Read notes of one client in the state for its phone. */
private const val LISTED_READ = 20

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
        get() = keyOf(client, id)

    companion object {
        fun keyOf(client: String, id: String): String = "$client/$id"
    }
}

/** A note on display. */
data class FrameNote(
    val key: String,
    val sender: String,
    val text: String,
    val receivedAt: Instant,
    /** Null until somebody has confirmed the note. */
    val readAt: Instant? = null,
) {
    /** Day in the calendar to which the note belongs. */
    fun dayIn(zone: ZoneId): LocalDate = receivedAt.atZone(zone).toLocalDate()
}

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

    /** Drops the notes of clients that are gone and those that somebody has read long ago. */
    fun tidy(clients: Set<String>, now: Instant): NoteBook {
        val oldest = now.minus(Duration.ofDays(KEPT_DAYS)).epochSecond
        return NoteBook(notes.filter { it.client in clients && (it.readAt == null || it.receivedAt >= oldest) })
    }

    /** What the frame tells [client] about its notes: all unread and the last read ones, the latest first. */
    fun statesFor(client: String): List<NoteState> {
        val listed = unread.filter { it.client == client } + read.filter { it.client == client }.take(LISTED_READ)
        return listed.sortedByDescending { it.receivedAt }.map { NoteState(it.id, it.text, it.receivedAt, it.readAt) }
    }
}

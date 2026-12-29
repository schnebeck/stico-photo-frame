// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.notes

import de.schnebeck.photoframe.link.NoteText
import java.time.Duration
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NoteBookTest {
    private fun note(id: String, time: Long, client: String = "a") = StoredNote(id, client, "Text $id", time)

    @Test
    fun `unread notes are in the order of their arrival`() {
        val book = NoteBook().with(note("2", 20)).with(note("1", 10, client = "b")).with(note("3", 30))
        assertEquals(listOf("1", "2", "3"), book.unread.map { it.id })
        val confirmed = book.confirm(setOf("b/1", "a/3"), Instant.ofEpochSecond(99))
        assertEquals(listOf("2"), confirmed.unread.map { it.id })
        assertEquals(listOf("3", "1"), confirmed.read.map { it.id })
        // The first confirmation counts
        val again = confirmed.confirm(setOf("a/3"), Instant.ofEpochSecond(200))
        assertEquals(99L, again.read.first().readAt)
    }

    @Test
    fun `the same note only counts once for each client`() {
        val book = NoteBook().with(note("1", 10))
        assertSame(book, book.with(note("1", 50)))
        assertEquals(2, book.with(note("1", 50, client = "b")).notes.size)
    }

    @Test
    fun `each client has its own limit`() {
        val full = (1..NoteText.MAX_UNREAD).fold(NoteBook()) { book, number -> book.with(note("$number", 1)) }
        assertTrue(full.isFullFor("a"))
        assertFalse(full.isFullFor("b"))
        assertFalse(full.confirm(setOf("a/1"), Instant.EPOCH).isFullFor("a"))
    }

    @Test
    fun `notes read a year ago and those of excluded clients go`() {
        val day = Duration.ofDays(1).seconds
        val notes = listOf(note("old", 0), note("kept", 40 * day), note("x", 400 * day, client = "b"), note("new", 1))
        val book = NoteBook(notes).confirm(setOf("a/old", "a/kept", "b/x"), Instant.ofEpochSecond(400 * day))
        val tidy = book.tidy(setOf("a"), Instant.ofEpochSecond(400 * day))
        assertEquals(listOf("new"), tidy.unread.map { it.id })
        assertEquals(listOf("kept"), tidy.read.map { it.id })
    }

    @Test
    fun `the phone learns about the last read notes and all unread ones`() {
        val keys = (1..30).map { "a/$it" }.toSet()
        val notes = (1..30).map { note("$it", it.toLong()) } + note("new", 0)
        val states = NoteBook(notes).confirm(keys, Instant.EPOCH).statesFor("a")
        assertEquals(21, states.size)
        assertEquals(listOf("30", "new"), listOf(states.first().id, states.last().id))
    }

    @Test
    fun `a client only learns about its own notes`() {
        val book = NoteBook().with(note("1", 10)).with(note("2", 20)).with(note("3", 30, client = "b"))
        val states = book.confirm(setOf("a/1"), Instant.ofEpochSecond(99)).statesFor("a")
        assertEquals(listOf("2" to null, "1" to 99L), states.map { it.id to it.readAt })
        assertEquals(listOf(20L, 10L), states.map { it.receivedAt })
    }

    @Test
    fun `sheets take as many notes as fit`() {
        assertEquals(listOf(2, 1, 1), SheetDivider.divide(listOf(40, 50, 30, 80), gap = 10, limit = 100))
        // A note that is too high still gets a sheet, and the ones after it another one
        assertEquals(listOf(1, 1), SheetDivider.divide(listOf(150, 10), gap = 10, limit = 100))
        assertEquals(emptyList<Int>(), SheetDivider.divide(emptyList(), gap = 10, limit = 100))
    }
}

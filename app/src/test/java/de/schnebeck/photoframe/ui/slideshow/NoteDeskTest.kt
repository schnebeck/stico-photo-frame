// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.pages.FramePage
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteDeskTest {
    private val unread = MutableStateFlow(emptyList<FrameNote>())
    private val read = MutableStateFlow(emptyList<FrameNote>())
    private val photoTime = MutableStateFlow(Duration.ZERO)
    private val notes = mockk<NoteRepository> {
        every { unread } returns this@NoteDeskTest.unread
        every { read } returns this@NoteDeskTest.read
        coEvery { confirm(any(), any()) } answers {
            val keys = firstArg<Set<String>>()
            this@NoteDeskTest.unread.value = this@NoteDeskTest.unread.value.filter { it.key !in keys }
        }
    }

    private fun note(key: String) = FrameNote(key, "Anna", "Text", Instant.EPOCH)

    private fun TestScope.director(): PageDirector =
        PageDirector(backgroundScope, flowOf(FrameInfo()), { InterludeSettings() }, { currentTime }) { null }

    private fun TestScope.desk(director: PageDirector) = NoteDesk(backgroundScope, notes, director, photoTime)

    @Test
    fun `a read note comes back on request and goes by itself`() = runTest {
        val director = director()
        val desk = desk(director)
        read.value = listOf(note("a"))
        runCurrent()
        assertFalse(desk.repeat("b"))
        assertNull(director.page.value)
        assertTrue(desk.repeat("a"))
        assertEquals(FramePage.RepeatedNote(note("a")), director.page.value?.page)
        assertTrue(director.page.value!!.isPicture)
        director.onTimeOver()
        assertNull(director.page.value)
    }

    @Test
    fun `an unread note only needs its place on the display`() = runTest {
        val director = director()
        val desk = desk(director)
        director.openIfAvailable(Interlude.OVERVIEW)
        unread.value = listOf(note("a"))
        runCurrent()
        assertTrue(desk.repeat("a"))
        runCurrent()
        assertEquals(FramePage.Notes, director.page.value?.page)
    }

    @Test
    fun `notes stay until the last one is confirmed`() = runTest {
        val director = director()
        val desk = desk(director)
        runCurrent()
        assertNull(director.page.value)
        unread.value = listOf(note("a"), note("b"))
        runCurrent()
        assertEquals(FramePage.Notes, director.page.value?.page)
        advanceTimeBy(100_000.seconds)
        desk.confirm(setOf("a"))
        runCurrent()
        assertEquals(FramePage.Notes, director.page.value?.page)
        desk.confirm(setOf("b"))
        runCurrent()
        assertNull(director.page.value)
    }

    @Test
    fun `a page opened by hand stays, one that has come by itself makes way`() = runTest {
        val director = director()
        val desk = desk(director)
        director.open(FramePage.Agenda)
        unread.value = listOf(note("a"))
        desk.onArrival()
        runCurrent()
        assertEquals(FramePage.Agenda, director.page.value?.page)
        director.close()
        runCurrent()
        assertEquals(FramePage.Notes, director.page.value?.page)
        director.openIfAvailable(Interlude.OVERVIEW)
        runCurrent()
        assertEquals(FramePage.Overview, director.page.value?.page)
        desk.onArrival()
        runCurrent()
        assertEquals(FramePage.Notes, director.page.value?.page)
    }

    @Test
    fun `a photo from a phone has its time before the notes`() = runTest {
        val director = director()
        desk(director)
        photoTime.value = 30.seconds
        unread.value = listOf(note("a"))
        advanceTimeBy(29.seconds)
        assertNull(director.page.value)
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(FramePage.Notes, director.page.value?.page)
    }
}

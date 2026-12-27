// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.NoteText
import de.schnebeck.photoframe.link.Outcome
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.nio.file.Path
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@OptIn(ExperimentalCoroutinesApi::class)
class NoteCommandsTest {
    @TempDir
    lateinit var directory: Path

    private val received = Instant.ofEpochSecond(1_000)
    private val config = MutableStateFlow(testConfig)
    private val clients = mockk<ClientStore>()
    private val settings = mockk<SettingsRepository>()
    private val target = mockk<DisplayTarget>(relaxed = true)
    private val display = RemoteDisplay()
    private var time = LocalTime.NOON

    @BeforeEach
    fun prepare() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { clients.config } returns config
        coEvery { clients.current() } answers { config.value }
        coEvery { settings.currentSettings() } returns FrameSettings()
        display.onOpened(target)
    }

    @AfterEach
    fun finish() = Dispatchers.resetMain()

    private fun TestScope.repository() = NoteRepository(
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            directory.resolve("notes.preferences_pb").toFile()
        },
        clients,
    )

    private fun commands(notes: NoteRepository) =
        NoteCommands(notes, display, QuietHours(display, settings) { time })

    private fun note(text: String) = FrameCommand.LeaveNote(LinkLayout.newId(), text)

    @Test
    fun `a note keeps its sender, its text and the time of its arrival`() = runTest {
        val notes = repository()
        assertEquals(Outcome.DONE, commands(notes).leave(anna, note("Coffee\n at three"), received).outcome)
        val stored = notes.unread.first().single()
        assertEquals("Anna", stored.sender)
        assertEquals("Coffee\nat three", stored.text)
        assertEquals(received, stored.receivedAt)
        verify { target.onNote() }
    }

    @Test
    fun `unusable notes and too many of them are refused`() = runTest {
        val notes = repository()
        val commands = commands(notes)
        assertEquals(Outcome.FAILED, commands.leave(anna, note(" \n "), received).outcome)
        assertEquals(Outcome.FAILED, commands.leave(anna, FrameCommand.LeaveNote("../x", "Text"), received).outcome)
        repeat(NoteText.MAX_UNREAD) {
            assertEquals(Outcome.DONE, commands.leave(anna, note("$it"), received).outcome)
        }
        assertEquals(Outcome.FULL, commands.leave(anna, note("one more"), received).outcome)
        assertEquals(Outcome.DONE, commands.leave(paul, note("from Paul"), received).outcome)
        notes.confirm(setOf(notes.unread.first().first().key))
        assertEquals(Outcome.DONE, commands.leave(anna, note("one more"), received).outcome)
    }

    @Test
    fun `a note lights up the frame by day and waits for the morning at night`() = runTest {
        val notes = repository()
        val commands = commands(notes)
        var wakes = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { display.wakes.collect { wakes++ } }
        display.onAwakeChanged(false)
        commands.leave(anna, note("by day"), received)
        assertEquals(1, wakes)
        time = LocalTime.of(23, 0)
        assertEquals(Outcome.DONE, commands.leave(anna, note("at night"), received).outcome)
        assertEquals(1, wakes)
        assertEquals(listOf("by day", "at night"), notes.unread.first().map { it.text })
    }

    @Test
    fun `the confirmation reaches the sender with its time`() = runTest {
        val notes = repository()
        val command = note("Text")
        commands(notes).leave(anna, command, received)
        notes.confirm(notes.unread.first().map { it.key }.toSet(), Instant.ofEpochSecond(2_000))
        val state = notes.book.first().statesFor(anna.id).single()
        assertEquals(command.id, state.id)
        assertEquals(1_000L, state.receivedAt)
        assertEquals(2_000L, state.readAt)
        assertTrue(notes.unread.first().isEmpty())
        assertEquals(listOf("Text"), notes.read.first().map { it.text })
        assertTrue(notes.book.first().statesFor(paul.id).isEmpty())
    }

    @Test
    fun `notes of an excluded client disappear from the display`() = runTest {
        val notes = repository()
        commands(notes).leave(anna, note("Text"), received)
        config.value = testConfig.copy(clients = listOf(paul))
        assertTrue(notes.unread.first().isEmpty())
        config.value = testConfig
        notes.clear()
        assertTrue(notes.unread.first().isEmpty())
    }
}

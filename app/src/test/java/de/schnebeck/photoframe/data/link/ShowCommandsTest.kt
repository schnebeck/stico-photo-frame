// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.Outcome
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShowCommandsTest {
    private val clients = mockk<ClientStore>()
    private val photos = mockk<PhotoRepository>()
    private val settings = mockk<SettingsRepository>()
    private val display = RemoteDisplay()
    private var time = LocalTime.NOON
    private val commands = ShowCommands(clients, photos, display, QuietHours(display, settings) { time })
    private val stored = MutableStateFlow(listOf(testPhoto("/Photos/a.jpg", "1.jpg")))
    private val overview = FrameCommand.ShowPage(Interlude.OVERVIEW)
    private val shown = mutableListOf<Any>()
    private val target = object : DisplayTarget {
        override fun showPhoto(photo: Photo) {
            shown += photo.id
        }

        override suspend fun showPage(page: Interlude): Boolean {
            shown += page
            return page != Interlude.WEATHER
        }

        override fun onNote() = Unit

        override fun showNote(key: String): Boolean {
            shown += key
            return key.endsWith("known")
        }
    }

    @BeforeEach
    fun prepare() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { clients.current() } returns testConfig
        coEvery { settings.currentSettings() } returns FrameSettings()
        every { photos.photos } returns stored
        display.onOpened(target)
    }

    @AfterEach
    fun finish() = Dispatchers.resetMain()

    @Test
    fun `a client calls up its own notes only`() = runTest {
        assertEquals(Outcome.DONE, commands.showNote(anna, FrameCommand.ShowNote("known")).outcome)
        assertEquals(Outcome.NOT_FOUND, commands.showNote(paul, FrameCommand.ShowNote("gone")).outcome)
        assertEquals(listOf<Any>("${anna.id}/known", "${paul.id}/gone"), shown)
        time = LocalTime.of(23, 0)
        display.onAwakeChanged(false)
        assertEquals(Outcome.ASLEEP, commands.showNote(anna, FrameCommand.ShowNote("known")).outcome)
    }

    @Test
    fun `an own photo is shown as soon as it has arrived`() = runTest {
        val path = "${testConfig.photoFolder(anna.id)}/x.jpg"
        assertEquals(Outcome.NOT_FOUND, commands.showOwnPhoto(anna, "x.jpg").outcome)
        stored.value += testPhoto(path, "2.jpg")
        assertEquals(Outcome.DONE, commands.showOwnPhoto(anna, "x.jpg").outcome)
        // The photo of somebody else is no own photo
        assertEquals(Outcome.NOT_FOUND, commands.showOwnPhoto(paul, "x.jpg").outcome)
        assertEquals(listOf<Any>(path), shown)
    }

    @Test
    fun `the reply tells why nothing is shown`() = runTest {
        assertEquals(Outcome.DONE, commands.showPage(overview).outcome)
        assertEquals(Outcome.NOT_FOUND, commands.showPage(FrameCommand.ShowPage(Interlude.WEATHER)).outcome)
        assertEquals(Outcome.NOT_FOUND, commands.showPhoto("9.jpg").outcome)
        display.onClosed(target)
        assertEquals(Outcome.BUSY, commands.showPage(overview).outcome)
    }

    @Test
    fun `a client wakes the dark frame by day but not at night`() = runTest {
        var wakes = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { display.wakes.collect { wakes++ } }
        display.onAwakeChanged(false)
        assertEquals(Outcome.DONE, commands.showPhoto("1.jpg").outcome)
        assertEquals(1, wakes)
        time = LocalTime.of(23, 0)
        assertEquals(Outcome.ASLEEP, commands.showPhoto("1.jpg").outcome)
        assertEquals(Outcome.ASLEEP, commands.showOwnPhoto(anna, "x.jpg").outcome)
        assertEquals(1, wakes)
        // Somebody has woken it with a tap
        display.onAwakeChanged(true)
        assertEquals(Outcome.DONE, commands.showPhoto("1.jpg").outcome)
        assertTrue(shown.isNotEmpty())
    }

    @Test
    fun `the night is the off time of the schedule`() = runTest {
        val standby = FrameSettings().standby.copy(scheduleEnabled = true, onMinute = 17 * 60, offMinute = 21 * 60)
        coEvery { settings.currentSettings() } returns FrameSettings(standby = standby)
        display.onAwakeChanged(false)
        assertEquals(Outcome.ASLEEP, commands.showPage(overview).outcome)
        time = LocalTime.of(18, 0)
        assertEquals(Outcome.DONE, commands.showPage(overview).outcome)
    }
}

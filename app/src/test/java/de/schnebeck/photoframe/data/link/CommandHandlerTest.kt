// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.domain.model.VideoMode
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DavItem
import de.schnebeck.photoframe.link.DavListing
import de.schnebeck.photoframe.link.DisplayMode
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.Invitation
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import de.schnebeck.photoframe.link.ReportGap
import de.schnebeck.photoframe.link.SettingsPatch
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CommandHandlerTest {
    private val participant = ClientRecord("a".repeat(16), "Anna", ClientRole.PARTICIPANT, "1")
    private val manager = ClientRecord("b".repeat(16), "Paul", ClientRole.MANAGER, "2")
    private val config = LinkConfig("f".repeat(16), "Frame", listOf(participant, manager))
    private val clients = mockk<ClientStore>()
    private val access = mockk<ClientAccess>()
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val shows = mockk<ShowCommands>()
    private val photoCommands = mockk<PhotoCommands>()
    private val scheduler = mockk<WorkScheduler>(relaxed = true)
    private val notes = mockk<NoteCommands>()
    private val handler = CommandHandler(clients, access, settings, scheduler, shows, photoCommands, notes)
    private val received = Instant.ofEpochSecond(1_000)

    @BeforeEach
    fun prepare() {
        coEvery { clients.current() } returns config
    }

    private suspend fun handle(client: ClientRecord, command: FrameCommand): Reply =
        handler.handle(client, command, received)

    @Test
    fun `everybody can leave a note`() = runTest {
        val note = FrameCommand.LeaveNote("c".repeat(16), "Text")
        coEvery { notes.leave(participant, note, received) } returns Reply(Outcome.DONE)
        assertEquals(Outcome.DONE, handle(participant, note).outcome)
    }

    @Test
    fun `a participant cannot use the commands of a manager`() = runTest {
        val forbidden = listOf(
            FrameCommand.ShowPhoto("1.jpg"),
            FrameCommand.ChangeSettings(JsonObject(emptyMap())),
            FrameCommand.SetFavorites(setOf("1.jpg"), true),
            FrameCommand.SetHidden(setOf("1.jpg"), true),
            FrameCommand.DeletePhotos(setOf("1.jpg")),
            FrameCommand.RestorePhotos(setOf("1.jpg")),
            FrameCommand.ListFolders("/"),
            FrameCommand.UseFolder("/Secret", true),
            FrameCommand.Invite("Eve"),
        )
        for (command in forbidden) {
            assertEquals(Outcome.NOT_ALLOWED, handle(participant, command).outcome, command.toString())
        }
        coVerify(exactly = 0) { access.invite(any(), any(), any()) }
    }

    @Test
    fun `whether videos are shown decides about the files, how long they run does not`() = runTest {
        var current = FrameSettings()
        val change = slot<(FrameSettings) -> FrameSettings>()
        coEvery { settings.currentSettings() } answers { current }
        coEvery { settings.update(capture(change)) } answers { current = change.captured(current) }
        suspend fun choose(mode: VideoMode): Reply {
            val wanted = current.copy(slideshow = current.slideshow.copy(videos = mode))
            return handle(manager, FrameCommand.ChangeSettings(SettingsPatch.between(current, wanted)))
        }
        assertEquals(Outcome.DONE, choose(VideoMode.WHOLE).outcome)
        coVerify(exactly = 0) { scheduler.syncNow() }
        assertEquals(Outcome.DONE, choose(VideoMode.OFF).outcome)
        assertEquals(VideoMode.OFF, current.slideshow.videos)
        coVerify(exactly = 1) { scheduler.syncNow() }
    }

    @Test
    fun `folders can be exchanged but not all removed`() = runTest {
        var sources = FrameSources(folders = listOf("/Photos"))
        val change = slot<(FrameSources) -> FrameSources>()
        coEvery { settings.updateSources(capture(change)) } answers { sources = change.captured(sources) }
        assertEquals(Outcome.NOT_ALLOWED, handle(manager, FrameCommand.UseFolder("/Photos", false)).outcome)
        assertEquals(Outcome.DONE, handle(manager, FrameCommand.UseFolder("Summer/", true)).outcome)
        assertEquals(Outcome.DONE, handle(manager, FrameCommand.UseFolder("/Photos", false)).outcome)
        assertEquals(listOf("/Summer"), sources.folders)
        assertEquals(Outcome.NOT_ALLOWED, handle(manager, FrameCommand.UseFolder("/../x", true)).outcome)
        assertEquals(Outcome.NOT_ALLOWED, handle(manager, FrameCommand.UseFolder("/Stico-Photoframe", true)).outcome)
        coVerify(exactly = 2) { scheduler.syncNow() }
    }

    @Test
    fun `a folder takes its subfolders along and keeps that choice`() = runTest {
        var sources = FrameSources(folders = listOf("/Photos", "/Sea"))
        val change = slot<(FrameSources) -> FrameSources>()
        coEvery { settings.updateSources(capture(change)) } answers { sources = change.captured(sources) }
        handle(manager, FrameCommand.UseFolder("/Photos", isUsed = true, withSubfolders = true))
        assertEquals(setOf("/Photos"), sources.deepFolders)
        handle(manager, FrameCommand.UseFolder("/Photos", isUsed = true))
        assertEquals(setOf("/Photos"), sources.deepFolders)
        handle(manager, FrameCommand.UseFolder("/Photos", isUsed = true, withSubfolders = false))
        assertEquals(emptySet<String>(), sources.deepFolders)
        handle(manager, FrameCommand.UseFolder("/New", isUsed = true, withSubfolders = true))
        handle(manager, FrameCommand.UseFolder("/New", isUsed = false))
        assertEquals(FrameSources(folders = listOf("/Photos", "/Sea")), sources)
    }

    @Test
    fun `the list of folders leaves out the folder of the frame itself`() = runTest {
        val folder = mockk<DavFolder>()
        coEvery { access.accountFolder() } returns folder
        val names = listOf("b" to true, "Stico-Photoframe" to true, "A" to true, "x.jpg" to false, ".trash" to true)
        coEvery { folder.list("/") } returns
            DavListing(names.map { (name, isFolder) -> DavItem(name, null, isFolder, null) }, Instant.now())
        assertEquals(listOf("A", "b"), handle(manager, FrameCommand.ListFolders("")).folders)
    }

    @Test
    fun `everybody gets an answer to a greeting`() = runTest {
        assertEquals(Outcome.DONE, handle(participant, FrameCommand.Greet).outcome)
        assertEquals(Outcome.DONE, handle(manager, FrameCommand.Greet).outcome)
    }

    @Test
    fun `a manager can only invite participants`() = runTest {
        val invitation = Invitation("https://a.example", "token1234", "password1234", "Frame")
        coEvery { access.invite("Eve", ClientRole.PARTICIPANT, manager.id) } returns invitation
        val reply = handle(manager, FrameCommand.Invite("  Eve\n"))
        assertEquals(invitation, Invitation.find(reply.invitation.orEmpty()))
        assertEquals(Outcome.NOT_ALLOWED, handle(manager, FrameCommand.Invite(" ")).outcome)
    }

    @Test
    fun `a sender only learns about hearts at own photos`() {
        val own = config.photoFolder(participant.id)
        val stored = listOf("$own/a.jpg", "/Photos/b.jpg", "${config.photoFolder(manager.id)}/c.jpg")
            .map { testPhoto(it, "1.jpg").copy(isFavorite = true) } + testPhoto("$own/d.jpg", "2.jpg")
        val sources = FrameSources(folders = listOf("/Photos"))
        val state = StatePublisher.stateFor(participant, config, FrameSettings(), sources, stored, FrameFacts())
        assertEquals(listOf("a.jpg"), state.favorites)
        assertTrue(state.repeatsNotes)
    }

    @Test
    fun `participants learn nothing about folders and settings`() {
        val sources = FrameSources(folders = listOf("/Photos"))
        val current = FrameSettings()
        val stored = listOf(testPhoto("/Photos/a.jpg", "1.jpg"))
        val facts = FrameFacts(
            canSwitchOff = true,
            reportGap = ReportGap.MUTE,
            restsUntil = Instant.ofEpochSecond(60),
            display = DisplayMode.DARK,
        )
        val forParticipant = StatePublisher.stateFor(participant, config, current, sources, stored, facts)
        assertEquals(null, forParticipant.control)
        // Everybody has to know when a photo arrives
        assertEquals(current.syncIntervalMinutes, forParticipant.looksEveryMinutes)
        assertEquals(ReportGap.MUTE, forParticipant.reportGap)
        assertEquals(60L, forParticipant.restsUntil)
        assertEquals(DisplayMode.DARK, forParticipant.display)
        assertTrue(forParticipant.showsVideos)
        val silent = current.copy(slideshow = current.slideshow.copy(videos = VideoMode.OFF))
        assertFalse(StatePublisher.stateFor(participant, config, silent, sources, stored, facts).showsVideos)
        val forManager = StatePublisher.stateFor(manager, config, current, sources, stored, facts)
        assertEquals(false, forManager.control?.folders?.first()?.withSubfolders)
        val counts = forManager.control?.folders?.map { it.path to it.photoCount }
        assertEquals(listOf("/Photos" to 1, "favorites" to 0), counts)
        assertTrue(forManager.control!!.canSwitchOff)
        val reported = StatePublisher.stateFor(manager, config, current, sources, stored, FrameFacts())
        assertEquals(null, reported.looksEveryMinutes)
    }
}

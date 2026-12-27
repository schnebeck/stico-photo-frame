// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DavItem
import de.schnebeck.photoframe.link.DavListing
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CommandInboxTest {
    private val now = Instant.parse("2026-12-27T12:00:00Z")
    private val client = ClientRecord(LinkLayout.newId(), "Anna", ClientRole.PARTICIPANT, "1")
    private val path = "clients/${client.id}"
    private val folder = mockk<DavFolder>(relaxed = true)
    private val handled = mutableListOf<FrameCommand>()
    private val arrivals = mutableListOf<Instant>()
    private val inbox = CommandInbox { _, command, receivedAt ->
        handled += command
        arrivals += receivedAt
        if (command is FrameCommand.Invite) throw IOException("no server") else Reply(Outcome.DONE)
    }

    private fun waiting(vararg commands: Triple<String, Long, FrameCommand?>) {
        val items = commands.map { (name, age, _) -> DavItem(name, null, false, now.minusSeconds(age)) }
        coEvery { folder.list("$path/commands") } returns DavListing(items, now)
        coEvery { folder.list("$path/replies") } returns DavListing(
            listOf(DavItem("old.json", null, false, now.minusSeconds(3_600)), DavItem("x.json", null, false, now)),
            now,
        )
        for ((name, _, command) in commands) {
            val text = command?.let { LinkJson.encode(FrameCommand.serializer(), it) } ?: "rubbish"
            coEvery { folder.readText("$path/commands/$name", any()) } returns text
        }
    }

    private fun verifyReply(name: String, outcome: Outcome) = coVerify {
        folder.writeText("$path/replies/$name", LinkJson.encode(Reply.serializer(), Reply(outcome)))
    }

    @Test
    fun `commands run in their order and old wishes to show something do not count`() = runTest {
        val (first, second, third) = List(3) { LinkLayout.newCommandFile(1_000L + it) }
        val overview = FrameCommand.ShowPage(Interlude.OVERVIEW)
        val weather = FrameCommand.ShowPage(Interlude.WEATHER)
        val folderCommand = FrameCommand.UseFolder("/A", true)
        waiting(Triple(third, 1, weather), Triple(second, 600, folderCommand), Triple(first, 600, overview))
        inbox.empty(folder, client)
        assertEquals(listOf(folderCommand, weather), handled)
        // The clock of the cloud counts, not the time at which the frame has looked
        assertEquals(listOf(now.minusSeconds(600), now.minusSeconds(1)), arrivals)
        verifyReply(first, Outcome.EXPIRED)
        verifyReply(third, Outcome.DONE)
        coVerify { folder.discard("$path/replies/old.json") }
        coVerify(exactly = 0) { folder.discard("$path/replies/x.json") }
    }

    @Test
    fun `rubbish and failures do not stop the others`() = runTest {
        val (first, second, third) = List(3) { LinkLayout.newCommandFile(1_000L + it) }
        val overview = FrameCommand.ShowPage(Interlude.OVERVIEW)
        waiting(
            Triple("notes.txt", 1, overview),
            Triple(first, 1, null),
            Triple(second, 1, FrameCommand.Invite("Eve")),
            Triple(third, 1, overview),
        )
        inbox.empty(folder, client)
        verifyReply(first, Outcome.FAILED)
        verifyReply(second, Outcome.FAILED)
        verifyReply(third, Outcome.DONE)
        coVerify { folder.discard("$path/commands/notes.txt") }
        coVerify(exactly = 0) { folder.readText("$path/commands/notes.txt", any()) }
    }
}

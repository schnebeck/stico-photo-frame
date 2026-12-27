// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.net.PayloadTooLargeException
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DavItem
import de.schnebeck.photoframe.link.DavListing
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ClientWatcherTest {
    private val anna = ClientRecord("a", "Anna", ClientRole.PARTICIPANT, "1")
    private val paul = ClientRecord("b", "Paul", ClientRole.PARTICIPANT, "2")
    private val folder = mockk<DavFolder>()
    private val watcher = ClientWatcher()

    private fun listing(vararg versions: Pair<String, String>) =
        DavListing(versions.map { (name, etag) -> DavItem(name, etag, true, null) }, Instant.now())

    private fun cloud(top: String, a: String, photos: String, commands: String) {
        coEvery { folder.etag("clients") } returns top
        coEvery { folder.list("clients") } returns listing("a" to a, "b" to "b1", "stranger" to "s")
        coEvery { folder.list("clients/a") } returns listing("photos" to photos, "commands" to commands)
        coEvery { folder.list("clients/b") } returns listing("photos" to "1", "commands" to "1")
    }

    @Test
    fun `only the changed part is reported`() = runTest {
        cloud("1", "a1", photos = "1", commands = "1")
        assertEquals(listOf("a", "b"), watcher.look(folder, listOf(anna, paul)).map { it.client.id })
        assertTrue(watcher.look(folder, listOf(anna, paul)).isEmpty())
        coVerify(exactly = 1) { folder.list("clients") }
        cloud("2", "a2", photos = "1", commands = "2")
        val expected = ClientChange(anna, hasNewPhotos = false, hasNewCommands = true)
        assertEquals(listOf(expected), watcher.look(folder, listOf(anna, paul)))
        watcher.forget(anna)
        assertEquals(listOf(anna), watcher.look(folder, listOf(anna, paul)).map { it.client })
    }

    @Test
    fun `an overfilled folder does not block the other clients`() = runTest {
        cloud("1", "a1", photos = "1", commands = "1")
        coEvery { folder.list("clients/a") } throws PayloadTooLargeException(1)
        assertEquals(listOf(paul), watcher.look(folder, listOf(anna, paul)).map { it.client })
    }
}

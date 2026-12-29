// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DavItem
import de.schnebeck.photoframe.link.DavListing
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class CatalogPublisherTest {
    private val folder = mockk<DavFolder>(relaxed = true)
    private val files = mockk<PhotoFiles>(relaxed = true)
    private val publisher = CatalogPublisher(files)
    private val thumbs = "catalog/thumbs"

    private fun cloudHolds(vararg names: String) {
        val items = names.map { DavItem(it, "1", false, null, null) }
        coEvery { folder.list(thumbs) } returns DavListing(items, Instant.EPOCH)
    }

    @Test
    fun `the frame looks up while many small pictures come and go`() = runTest {
        cloudHolds(*Array(25) { "old$it" })
        var looks = 0
        publisher.publish(folder, List(11) { testPhoto("/A/$it", "$it.jpg") }, testConfig) { looks++ }
        coVerify(exactly = 25) { folder.discard(any()) }
        assertEquals(2 + 3, looks)
    }

    @Test
    fun `after an interruption only the rest is done`() = runTest {
        cloudHolds("old1", "old2")
        coEvery { folder.discard("$thumbs/old2") } throws IOException("offline")
        assertThrows(IOException::class.java) {
            runBlocking { publisher.publish(folder, emptyList(), testConfig) }
        }
        coEvery { folder.discard("$thumbs/old2") } returns Unit
        publisher.publish(folder, emptyList(), testConfig)
        coVerify(exactly = 1) { folder.discard("$thumbs/old1") }
        coVerify(exactly = 2) { folder.discard("$thumbs/old2") }
        coVerify(exactly = 1) { folder.list(thumbs) }
    }
}

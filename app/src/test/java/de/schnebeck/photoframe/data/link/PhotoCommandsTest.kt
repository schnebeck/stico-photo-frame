// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DavItem
import de.schnebeck.photoframe.link.DavListing
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Outcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class PhotoCommandsTest {
    @TempDir
    lateinit var directory: File

    private val folder = testConfig.photoFolder(anna.id)
    private val sent = testPhoto("$folder/x.jpg", "2.jpg")
    private val hidden = testPhoto("/Photos/b.jpg", "3.jpg", isHidden = true)
    private val stored = listOf(testPhoto("/Photos/a.jpg", "1.jpg"), sent, hidden)
    private val photos = mockk<PhotoRepository>(relaxed = true) {
        every { stored } returns flowOf(this@PhotoCommandsTest.stored)
    }
    private val scheduler = mockk<WorkScheduler>(relaxed = true)
    private val files = mockk<DavFolder>(relaxed = true)
    private val trash = mockk<DavFolder>(relaxed = true)
    private val access = mockk<ClientAccess> {
        coEvery { accountFolder() } returns files
        coEvery { trashFolder() } returns trash
    }

    private fun fillTrash(vararg items: Pair<String, String>) {
        val content = items.map { (name, origin) -> DavItem(name, null, false, null, origin) }
        coEvery { trash.listTrash("trash") } returns DavListing(content, Instant.now())
    }

    private class Setup(val commands: PhotoCommands, val clients: ClientStore, val marks: PhotoMarkStore)

    private suspend fun TestScope.setup(): Setup {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(directory, "a.preferences_pb") }
        val clients = ClientStore(store)
        clients.update { testConfig }
        val marks = PhotoMarkStore(store)
        return Setup(PhotoCommands(photos, marks, PhotoBin(access, clients, photos), scheduler), clients, marks)
    }

    @Test
    fun `marks apply to several photos and reach hidden ones`() = runTest {
        val setup = setup()
        val both = setOf("1.jpg", "2.jpg")
        assertEquals(Outcome.DONE, setup.commands.setFavorites(FrameCommand.SetFavorites(both, true)).outcome)
        assertEquals(setOf("/Photos/a.jpg", sent.id), setup.marks.marks.first().favorites)
        setup.marks.setHidden(setOf(hidden.id), true)
        assertEquals(Outcome.DONE, setup.commands.setHidden(FrameCommand.SetHidden(setOf("3.jpg"), false)).outcome)
        assertTrue(setup.marks.marks.first().hidden.isEmpty())
        val unknown = FrameCommand.SetHidden(setOf("9.jpg"), true)
        assertEquals(Outcome.NOT_FOUND, setup.commands.setHidden(unknown).outcome)
        val tooMany = List(LinkLayout.MAX_PHOTOS_AT_ONCE + 1) { "$it.jpg" }.toSet()
        assertEquals(Outcome.NOT_ALLOWED, setup.commands.delete(FrameCommand.DeletePhotos(tooMany)).outcome)
    }

    @Test
    fun `only photos of clients are deleted and they can come back`() = runTest {
        val setup = setup()
        val origin = sent.id.drop(1)
        fillTrash("x.jpg.d100" to origin, "x.jpg.d200" to origin, "other.jpg.d300" to "Photos/other.jpg")
        val command = FrameCommand.DeletePhotos(setOf("1.jpg", "2.jpg"))
        assertEquals(Outcome.DONE, setup.commands.delete(command).outcome)
        coVerify(exactly = 1) { files.delete(any()) }
        coVerify { files.delete(sent.id) }
        coVerify { photos.forget(sent.id) }
        val listed = setup.clients.current().restorable.single()
        assertEquals("2.jpg" to "Anna", listed.id to listed.sender)

        assertEquals(Outcome.DONE, setup.commands.restore(FrameCommand.RestorePhotos(setOf("2.jpg"))).outcome)
        coVerify(exactly = 1) { trash.move("trash/x.jpg.d200", "restore/x.jpg.d200") }
        assertTrue(setup.clients.current().deleted.isEmpty())
        val again = setup.commands.restore(FrameCommand.RestorePhotos(setOf("2.jpg")))
        assertEquals(Outcome.NOT_FOUND, again.outcome)
    }

    @Test
    fun `a photo is not offered if the trash bin does not hold it`() = runTest {
        val setup = setup()
        fillTrash()
        setup.commands.delete(FrameCommand.DeletePhotos(setOf("2.jpg")))
        assertTrue(setup.clients.current().deleted.isEmpty())
    }

    @Test
    fun `photos are deleted even if the trash bin cannot be read`() = runTest {
        val setup = setup()
        coEvery { trash.listTrash("trash") } throws IOException("too large")
        assertEquals(Outcome.DONE, setup.commands.delete(FrameCommand.DeletePhotos(setOf("2.jpg"))).outcome)
        coVerify { files.delete(sent.id) }
        assertEquals("2.jpg", setup.clients.current().restorable.single().id)
    }

    @Test
    fun `a photo without its folder does not come back`() = runTest {
        val setup = setup()
        fillTrash("x.jpg.d100" to sent.id.drop(1))
        setup.commands.delete(FrameCommand.DeletePhotos(setOf("2.jpg")))
        setup.clients.update { it.without(anna.id) }
        assertEquals(Outcome.NOT_FOUND, setup.commands.restore(FrameCommand.RestorePhotos(setOf("2.jpg"))).outcome)
        coVerify(exactly = 0) { trash.move(any(), any()) }
    }

    @Test
    fun `the catalogue separates hidden and deleted photos`() {
        val entry = CatalogPublisher.entryOf(sent, testConfig.photoFolders)
        val catalog = CatalogPublisher.catalogOf(stored.filter { it != sent }, testConfig.withDeleted(entry))
        assertEquals(listOf("1.jpg"), catalog.photos.map { it.id })
        assertEquals(listOf("3.jpg"), catalog.hidden.map { it.id })
        assertEquals(listOf("2.jpg"), catalog.deleted.map { it.id })
        // A photo that has arrived again is no deleted one
        assertTrue(CatalogPublisher.catalogOf(stored, testConfig.withDeleted(entry)).deleted.isEmpty())
    }

    @Test
    fun `the catalogue holds the latest photos of a large folder and all of the small ones`() {
        val large = List(10) { testPhoto("/Large/$it", "l$it", isHidden = it == 0) }
        val small = List(3) { testPhoto("/Small/$it", "s$it") }
        val sent = List(2) { testPhoto("/Sent/$it", "c$it") }
        val listed = CatalogPublisher.excerptOf(large + small + sent, setOf("/Sent"), limit = 9)
        assertEquals("l0 l7 l8 l9 s0 s1 s2 c0 c1", listed.joinToString(" ") { it.file.name })
        assertEquals(15, CatalogPublisher.excerptOf(large + small + sent, emptySet(), limit = 15).size)
    }
}

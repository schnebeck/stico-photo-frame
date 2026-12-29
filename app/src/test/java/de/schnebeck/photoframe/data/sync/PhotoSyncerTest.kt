// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.db.FolderDao
import de.schnebeck.photoframe.data.db.FolderEntity
import de.schnebeck.photoframe.data.db.PhotoDao
import de.schnebeck.photoframe.data.db.PhotoEntity
import de.schnebeck.photoframe.data.db.PhotoPlace
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.image.StorageFullException
import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.webdav.RemotePicture
import de.schnebeck.photoframe.data.webdav.WebDavClient
import de.schnebeck.photoframe.domain.config.ConnectionError
import de.schnebeck.photoframe.domain.model.FrameCredentials
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PhotoSyncerTest {
    private val webDav = mockk<WebDavClient>()
    private val importer = mockk<PhotoImporter>()
    private val photoDao = mockk<PhotoDao>(relaxed = true)
    private val folderDao = mockk<FolderDao>(relaxed = true)
    private val files = mockk<PhotoFiles>(relaxed = true)
    private val room = ArchiveRoom(files, photoDao, maxPhotos = 3)
    private val syncer = PhotoSyncer(webDav, importer, photoDao, folderDao, files, room)
    private val credentials = FrameCredentials("https://a.example", "u", "p")

    private fun entity(path: String, etag: String) = PhotoEntity(
        path, "/A", etag, null, "$etag.jpg", null, null, 4, 3, "LANDSCAPE", null, null, null,
    )

    private fun remote(vararg images: Pair<String, String>) =
        images.map { (path, etag) -> RemotePicture(path, etag, null) }

    @BeforeEach
    fun prepare() {
        coEvery { folderDao.etag("/A") } returns "old+videos"
        coEvery { webDav.folderEtag(any(), "/A") } returns "new"
        coEvery { importer.import(any(), any(), any()) } answers {
            thirdArg<RemotePicture>().let { entity(it.path, it.etag) }
        }
    }

    @Test
    fun `an unchanged folder is not listed`() = runTest {
        coEvery { webDav.folderEtag(any(), "/A") } returns "old"
        assertTrue(syncer.sync(credentials, SyncPlan(listOf("/A"))).isSuccess)
        coVerify(exactly = 0) { webDav.pictures(any(), any()) }
    }

    @Test
    fun `a limited folder gives its latest photos only`() = runTest {
        val images = List(600) { RemotePicture("/A/$it", "$it", Instant.ofEpochSecond(it.toLong())) }
        coEvery { photoDao.inFolder("/A") } returns emptyList()
        coEvery { webDav.pictures(any(), "/A") } returns images
        coEvery { photoDao.fileNames() } returns emptyList()
        assertEquals(500, syncer.sync(credentials, SyncPlan(listOf("/A"), limited = setOf("/A"))).downloaded)
        coVerify(exactly = 0) { importer.import(any(), any(), images.first()) }
        coVerify { importer.import(any(), any(), images.last()) }
        assertEquals(600, syncer.sync(credentials, SyncPlan(listOf("/A"))).downloaded)
    }

    @Test
    fun `only new and changed images are transferred, missing ones removed`() = runTest {
        coEvery { photoDao.inFolder("/A") } returns
            listOf(entity("/A/same", "1"), entity("/A/changed", "1"), entity("/A/gone", "1"))
        coEvery { webDav.pictures(any(), "/A") } returns
            remote("/A/same" to "1", "/A/changed" to "2", "/A/added" to "1")
        coEvery { photoDao.fileNames() } returns listOf("1.jpg", "2.jpg")

        val report = syncer.sync(credentials, SyncPlan(listOf("/A")))

        assertEquals(2, report.downloaded)
        assertEquals(1, report.removed)
        coVerify(exactly = 0) { importer.import(any(), any(), match { it.path == "/A/same" }) }
        coVerify { photoDao.delete(listOf("/A/gone")) }
        coVerify { folderDao.upsert(FolderEntity("/A", "new+videos")) }
        verify { files.retainOnly(setOf("1.jpg", "2.jpg")) }
    }

    @Test
    fun `a failed image leaves the folder open for the next sync`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1", "/A/2" to "1")
        coEvery { importer.import(any(), any(), match { it.path == "/A/1" }) } throws IOException("timeout")

        val report = syncer.sync(credentials, SyncPlan(listOf("/A")))

        assertEquals(1, report.downloaded)
        assertEquals(1, report.failed)
        assertTrue(report.isWorthRetrying)
        coVerify(exactly = 0) { folderDao.upsert(any()) }
    }

    @Test
    fun `a lost connection ends the folder after a few images`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns List(50) { RemotePicture("/A/$it", "1", null) }
        coEvery { importer.import(any(), any(), any()) } throws IOException("unreachable")

        val report = syncer.sync(credentials, SyncPlan(listOf("/A")))

        assertEquals(3, report.failed)
        assertEquals(ConnectionError.UNREACHABLE, report.folderErrors["/A"])
    }

    @Test
    fun `an unreachable server keeps all photos`() = runTest {
        coEvery { webDav.folderEtag(any(), any()) } throws IOException("offline")
        assertFalse(syncer.sync(credentials, SyncPlan(listOf("/A"))).isSuccess)
        coVerify(exactly = 0) { photoDao.delete(any()) }
    }

    @Test
    fun `a problem with one folder does not stop the others`() = runTest {
        coEvery { webDav.folderEtag(any(), "/B") } throws HttpStatusException(404)
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1")

        val report = syncer.sync(credentials, SyncPlan(listOf("/B", "/A")))

        assertEquals(mapOf("/B" to ConnectionError.FOLDER_NOT_FOUND), report.folderErrors)
        assertEquals(1, report.downloaded)
        assertFalse(report.isWorthRetrying)
    }

    @Test
    fun `without videos the same folder is looked through again`() = runTest {
        coEvery { webDav.folderEtag(any(), "/A") } returns "old"
        val video = RemotePicture("/A/v.mp4", "2", null, isVideo = true, size = 10)
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1") + video
        coEvery { photoDao.inFolder("/A") } returns listOf(entity("/A/1", "1"), entity("/A/v.mp4", "2"))
        assertEquals(1, syncer.sync(credentials, SyncPlan(listOf("/A"), withVideos = false)).removed)
        coVerify { photoDao.delete(listOf("/A/v.mp4")) }
        coVerify { folderDao.upsert(FolderEntity("/A", "old")) }
    }

    @Test
    fun `a video without enough space is left out and does not stop the photos`() = runTest {
        val video = RemotePicture("/A/v.mp4", "2", null, isVideo = true, size = 10)
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1") + video
        every { files.hasSpaceForVideo(10) } returns false
        val report = syncer.sync(credentials, SyncPlan(listOf("/A")))
        assertEquals(1, report.downloaded)
        assertTrue(report.isSuccess)
    }

    @Test
    fun `full storage ends the sync`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1", "/A/2" to "1")
        coEvery { importer.import(any(), any(), any()) } throws StorageFullException()

        val report = syncer.sync(credentials, SyncPlan(listOf("/A", "/B")))

        assertTrue(report.isStorageFull)
        coVerify(exactly = 1) { importer.import(any(), any(), any()) }
        coVerify(exactly = 0) { webDav.folderEtag(any(), "/B") }
    }

    @Test
    fun `folders that are not configured are dropped`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns emptyList()
        coEvery { photoDao.places() } returns listOf(PhotoPlace("/A/1", "/A"), PhotoPlace("/B/1", "/B"))
        syncer.sync(credentials, SyncPlan(listOf("/A")))
        coVerify(exactly = 1) { photoDao.delete(any()) }
        coVerify { photoDao.delete(listOf("/B/1")) }
        coVerify { folderDao.deleteOutside(listOf("/A")) }
    }

    @Test
    fun `a folder with subfolders is searched and leaves out what belongs to another one`() = runTest {
        val plan = SyncPlan(listOf("/A", "/A/own"), deep = setOf("/A"))
        val isWanted = slot<(String) -> Boolean>()
        coEvery { webDav.folderEtag(any(), any()) } returns "new"
        coEvery { webDav.pictures(any(), "/A/own") } returns remote("/A/own/2" to "1")
        coEvery { webDav.picturesBelow(any(), "/A", any(), capture(isWanted)) } answers {
            remote("/A/1" to "1", "/A/x/y/1" to "1", "/A/own/2" to "1", "/A/.x/1" to "1")
                .filter { isWanted.captured(it.path) }
        }
        assertEquals(3, syncer.sync(credentials, plan).downloaded)
        coVerify { importer.import(any(), "/A", match { it.path == "/A/x/y/1" }) }
        coVerify { importer.import(any(), "/A/own", match { it.path == "/A/own/2" }) }
        coVerify { folderDao.upsert(FolderEntity("/A", "new+videos+deep/A/own")) }
    }

    @Test
    fun `a large folder brings its latest photos until the device is full`() = runTest {
        val plan = SyncPlan(listOf("/A"), deep = setOf("/A"))
        val cloud = List(4) { RemotePicture("/A/$it", "1", Instant.ofEpochSecond(it.toLong())) }
        coEvery { photoDao.inFolder("/A") } returns emptyList()
        coEvery { webDav.picturesBelow(any(), "/A", 3, any()) } returns cloud.reversed().take(3)
        val report = syncer.sync(credentials, plan)
        assertEquals(3, report.downloaded)
        assertEquals(setOf("/A"), report.shortened)
        assertTrue(report.isSuccess)
        coVerify { folderDao.upsert(FolderEntity("/A", "new+videos+deep+cut")) }

        coEvery { folderDao.etag("/A") } returns "new+videos+deep+cut"
        coEvery { photoDao.count() } returns 3
        assertEquals(setOf("/A"), syncer.sync(credentials, plan).shortened)
        coVerify(exactly = 1) { webDav.picturesBelow(any(), any(), any(), any()) }
    }

    @Test
    fun `a photo that has made way is remembered as missing`() = runTest {
        val plan = SyncPlan(listOf("/A"), deep = setOf("/A"))
        // Two more photos on the device belong to other folders
        coEvery { photoDao.count() } returns 3
        coEvery { webDav.picturesBelow(any(), "/A", any(), any()) } returns
            remote("/A/0" to "1") + RemotePicture("/A/new", "1", Instant.ofEpochSecond(9))
        coEvery { photoDao.inFolder("/A") } returns listOf(entity("/A/0", "1").copy(lastModifiedMillis = 0L))
        val report = syncer.sync(credentials, plan)
        assertEquals(1, report.downloaded)
        assertEquals(setOf("/A"), report.shortened)
        coVerify { photoDao.delete(listOf("/A/0")) }
        coVerify { folderDao.upsert(FolderEntity("/A", "new+videos+deep+full")) }
    }

    @Test
    fun `a photo with a heart outlives a search that does not reach it`() = runTest {
        val plan = SyncPlan(listOf("/A"), deep = setOf("/A"), kept = setOf("/A/old", "/A/9"))
        fun photo(name: String, time: Long) = entity("/A/$name", "1").copy(lastModifiedMillis = time * 1_000)
        coEvery { photoDao.inFolder("/A") } returns listOf(photo("old", 1), photo("older", 1), photo("9", 9))
        coEvery { webDav.picturesBelow(any(), "/A", 3, any()) } returns
            List(3) { RemotePicture("/A/$it", "1", Instant.ofEpochSecond(it + 5L)) }
        syncer.sync(credentials, plan)
        coVerify { photoDao.delete(listOf("/A/older", "/A/9")) }
    }

    @Test
    fun `stored photos change their folder without a transfer`() = runTest {
        coEvery { photoDao.places() } returns listOf(PhotoPlace("/A/x/1", "/A/x"), PhotoPlace("/A/1", "/A"))
        coEvery { photoDao.inFolder("/A") } returns listOf(entity("/A/x/1", "1"), entity("/A/1", "1"))
        coEvery { webDav.picturesBelow(any(), "/A", any(), any()) } returns remote("/A/x/1" to "1", "/A/1" to "1")
        assertEquals(0, syncer.sync(credentials, SyncPlan(listOf("/A"), deep = setOf("/A"))).downloaded)
        coVerify { photoDao.move(listOf("/A/x/1"), "/A") }
        coVerify(exactly = 0) { photoDao.delete(any()) }
    }
}

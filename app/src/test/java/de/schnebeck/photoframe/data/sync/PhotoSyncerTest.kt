// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.db.FolderDao
import de.schnebeck.photoframe.data.db.FolderEntity
import de.schnebeck.photoframe.data.db.PhotoDao
import de.schnebeck.photoframe.data.db.PhotoEntity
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
    private val syncer = PhotoSyncer(webDav, importer, photoDao, folderDao, files)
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
        assertTrue(syncer.sync(credentials, listOf("/A")).isSuccess)
        coVerify(exactly = 0) { webDav.pictures(any(), any()) }
    }

    @Test
    fun `a limited folder gives its latest photos only`() = runTest {
        val images = List(600) { RemotePicture("/A/$it", "$it", Instant.ofEpochSecond(it.toLong())) }
        coEvery { photoDao.inFolder("/A") } returns emptyList()
        coEvery { webDav.pictures(any(), "/A") } returns images
        coEvery { photoDao.fileNames() } returns emptyList()
        assertEquals(500, syncer.sync(credentials, listOf("/A"), limited = setOf("/A")).downloaded)
        coVerify(exactly = 0) { importer.import(any(), any(), images.first()) }
        coVerify { importer.import(any(), any(), images.last()) }
        assertEquals(600, syncer.sync(credentials, listOf("/A")).downloaded)
    }

    @Test
    fun `only new and changed images are transferred, missing ones removed`() = runTest {
        coEvery { photoDao.inFolder("/A") } returns
            listOf(entity("/A/same", "1"), entity("/A/changed", "1"), entity("/A/gone", "1"))
        coEvery { webDav.pictures(any(), "/A") } returns
            remote("/A/same" to "1", "/A/changed" to "2", "/A/added" to "1")
        coEvery { photoDao.fileNames() } returns listOf("1.jpg", "2.jpg")

        val report = syncer.sync(credentials, listOf("/A"))

        assertEquals(2, report.downloaded)
        assertEquals(1, report.removed)
        coVerify(exactly = 0) { importer.import(any(), any(), match { it.path == "/A/same" }) }
        coVerify { photoDao.delete("/A/gone") }
        coVerify { folderDao.upsert(FolderEntity("/A", "new+videos")) }
        verify { files.retainOnly(setOf("1.jpg", "2.jpg")) }
    }

    @Test
    fun `a failed image leaves the folder open for the next sync`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1", "/A/2" to "1")
        coEvery { importer.import(any(), any(), match { it.path == "/A/1" }) } throws IOException("timeout")

        val report = syncer.sync(credentials, listOf("/A"))

        assertEquals(1, report.downloaded)
        assertEquals(1, report.failed)
        assertTrue(report.isWorthRetrying)
        coVerify(exactly = 0) { folderDao.upsert(any()) }
    }

    @Test
    fun `a lost connection ends the folder after a few images`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns List(50) { RemotePicture("/A/$it", "1", null) }
        coEvery { importer.import(any(), any(), any()) } throws IOException("unreachable")

        val report = syncer.sync(credentials, listOf("/A"))

        assertEquals(3, report.failed)
        assertEquals(ConnectionError.UNREACHABLE, report.folderErrors["/A"])
    }

    @Test
    fun `an unreachable server keeps all photos`() = runTest {
        coEvery { webDav.folderEtag(any(), any()) } throws IOException("offline")
        assertFalse(syncer.sync(credentials, listOf("/A")).isSuccess)
        coVerify(exactly = 0) { photoDao.delete(any()) }
    }

    @Test
    fun `a problem with one folder does not stop the others`() = runTest {
        coEvery { webDav.folderEtag(any(), "/B") } throws HttpStatusException(404)
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1")

        val report = syncer.sync(credentials, listOf("/B", "/A"))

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
        assertEquals(1, syncer.sync(credentials, listOf("/A"), withVideos = false).removed)
        coVerify { photoDao.delete("/A/v.mp4") }
        coVerify { folderDao.upsert(FolderEntity("/A", "old")) }
    }

    @Test
    fun `a video without enough space is left out and does not stop the photos`() = runTest {
        val video = RemotePicture("/A/v.mp4", "2", null, isVideo = true, size = 10)
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1") + video
        every { files.hasSpaceForVideo(10) } returns false
        val report = syncer.sync(credentials, listOf("/A"))
        assertEquals(1, report.downloaded)
        assertTrue(report.isSuccess)
    }

    @Test
    fun `full storage ends the sync`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns remote("/A/1" to "1", "/A/2" to "1")
        coEvery { importer.import(any(), any(), any()) } throws StorageFullException()

        val report = syncer.sync(credentials, listOf("/A", "/B"))

        assertTrue(report.isStorageFull)
        coVerify(exactly = 1) { importer.import(any(), any(), any()) }
        coVerify(exactly = 0) { webDav.folderEtag(any(), "/B") }
    }

    @Test
    fun `folders that are not configured are dropped`() = runTest {
        coEvery { webDav.pictures(any(), "/A") } returns emptyList()
        syncer.sync(credentials, listOf("/A"))
        coVerify { photoDao.deleteOutside(listOf("/A")) }
        coVerify { folderDao.deleteOutside(listOf("/A")) }
    }
}

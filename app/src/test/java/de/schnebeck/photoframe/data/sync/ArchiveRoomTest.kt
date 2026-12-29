// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.db.PhotoDao
import de.schnebeck.photoframe.data.db.PhotoEntity
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.webdav.RemotePicture
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ArchiveRoomTest {
    private val dropped = mutableListOf<String>()

    /** Bytes above the reserve for the other folders. */
    private var free = 0L

    private val photoDao = mockk<PhotoDao> {
        coEvery { delete(any()) } answers { dropped += firstArg<List<String>>() }
    }
    private val files = mockk<PhotoFiles> {
        every { sizeOf(any()) } returns PHOTO_BYTES
        every { lackingForArchive(any()) } answers { firstArg<Long>() - free }
        every { delete(any()) } answers { free += PHOTO_BYTES }
    }

    private fun stored(vararg days: Long) = days.map { day ->
        PhotoEntity(
            "/A/$day", "/A", "1", Instant.ofEpochSecond(day).toEpochMilli(), "$day.jpg",
            null, null, 4, 3, "LANDSCAPE", null, null, null,
        )
    }

    private fun picture(day: Long) = RemotePicture("/A/new$day", "1", Instant.ofEpochSecond(day))

    private fun video(day: Long, bytes: Long) =
        RemotePicture("/A/$day.mp4", "1", Instant.ofEpochSecond(day), isVideo = true, size = bytes)

    private suspend fun shelf(
        photos: List<PhotoEntity>,
        maxPhotos: Int,
        kept: Set<String> = emptySet(),
    ): ArchiveRoom.Shelf {
        coEvery { photoDao.count() } returns photos.size
        return ArchiveRoom(files, photoDao, maxPhotos).shelfFor(photos, kept)
    }

    @Test
    fun `the oldest photo makes way for a later one, never for an older one`() = runTest {
        val shelf = shelf(stored(30, 10, 20), maxPhotos = 3)
        assertFalse(shelf.isShortened)
        assertTrue(shelf.makeRoomFor(picture(40)))
        assertTrue(shelf.isShortened)
        shelf.onArrived()
        assertEquals(listOf("/A/10"), dropped)
        assertFalse(shelf.makeRoomFor(picture(5)))
        assertFalse(shelf.makeRoomFor(picture(20)))
        assertEquals(listOf("/A/10"), dropped)
    }

    @Test
    fun `a photo with a heart stays`() = runTest {
        val shelf = shelf(stored(10, 20, 30), maxPhotos = 3, kept = setOf("/A/10"))
        assertTrue(shelf.makeRoomFor(picture(40)))
        assertEquals(listOf("/A/20"), dropped)
    }

    @Test
    fun `without spare storage a small device still gets a basic stock`() = runTest {
        val shelf = shelf(stored(10), maxPhotos = 5_000)
        free = -1L
        repeat(999) {
            assertTrue(shelf.makeRoomFor(picture(5)))
            shelf.onArrived()
        }
        assertFalse(shelf.makeRoomFor(picture(5)))
        assertTrue(dropped.isEmpty())
    }

    @Test
    fun `a video takes the place of several photos, but only if they are enough`() = runTest {
        val shelf = shelf(stored(10, 20, 30), maxPhotos = 5_000)
        assertFalse(shelf.makeRoomFor(video(40, 4 * PHOTO_BYTES)))
        assertFalse(shelf.makeRoomFor(video(25, 3 * PHOTO_BYTES)))
        assertTrue(dropped.isEmpty())
        assertTrue(shelf.makeRoomFor(video(40, 2 * PHOTO_BYTES)))
        assertEquals(listOf("/A/10", "/A/20"), dropped)
    }

    @Test
    fun `older photos are searched for again as soon as there is a margin`() = runTest {
        val room = ArchiveRoom(files, photoDao, maxPhotos = 1_000)
        coEvery { photoDao.count() } returns 800
        assertFalse(room.hasRoomAgain())
        free = 256L * 1024L * 1024L
        assertTrue(room.hasRoomAgain())
        coEvery { photoDao.count() } returns 801
        assertFalse(room.hasRoomAgain())
    }

    @Test
    fun `the memory of the app limits the number of photos`() {
        val megabyte = 1024L * 1024L
        assertEquals(19_660, ArchiveRoom.photosFor(192 * megabyte))
        assertEquals(5_000, ArchiveRoom.photosFor(16 * megabyte))
        assertEquals(50_000, ArchiveRoom.photosFor(4_096 * megabyte))
    }

    private companion object {
        const val PHOTO_BYTES = 1_000L
    }
}

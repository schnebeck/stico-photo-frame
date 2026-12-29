// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.data.webdav.RemotePicture
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VideoChoiceTest {
    private val megabyte = 1024L * 1024L

    private fun photo(name: String) = RemotePicture("/A/$name", name, null)

    private fun video(name: String, megabytes: Long?, day: Long = 0) =
        RemotePicture("/A/$name", name, Instant.ofEpochSecond(day * 86_400), true, megabytes?.times(megabyte))

    private fun choose(vararg files: RemotePicture, withVideos: Boolean = true) =
        VideoChoice.of(files.toList(), withVideos).map { it.path.removePrefix("/A/") }

    @Test
    fun `photos come before the videos, the latest video first`() {
        val files = arrayOf(video("old.mp4", 5, day = 1), photo("a.jpg"), video("new.mp4", 5, day = 2))
        assertEquals(listOf("a.jpg", "new.mp4", "old.mp4"), choose(*files))
        assertEquals(listOf("a.jpg"), choose(*files, withVideos = false))
    }

    @Test
    fun `the moving part of a photo is no video of its own`() {
        val files = arrayOf(photo("IMG_1.JPG"), video("IMG_1.mov", 3), video("IMG_2.mov", 3))
        assertEquals(listOf("IMG_1.JPG", "IMG_2.mov"), choose(*files))
    }

    @Test
    fun `very large videos stay in the cloud, and so does what exceeds the size of a folder`() {
        assertEquals(emptyList<String>(), choose(video("film.mp4", 401), video("unknown.mp4", null)))
        val many = Array(10) { video("$it.mp4", 400, day = it.toLong()) }
        assertEquals(listOf("9.mp4", "8.mp4", "7.mp4", "6.mp4", "5.mp4"), choose(*many))
    }
}

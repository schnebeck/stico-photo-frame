// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.VideoClip
import de.schnebeck.photoframe.domain.model.VideoMode
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VideoTimeTest {
    private fun quiet(video: Duration, photo: Int = 30, mode: VideoMode = VideoMode.BEGINNING) =
        VideoTime.quiet(video, photo.seconds, mode)

    @Test
    fun `a long video ends early unless all of it is wanted`() {
        assertEquals(15.seconds, quiet(90.seconds))
        assertEquals(90.seconds, quiet(90.seconds, mode = VideoMode.WHOLE))
        assertEquals(12.seconds, quiet(12.seconds, photo = 10))
        assertEquals(15.seconds, quiet(16.seconds, photo = 10))
    }

    @Test
    fun `a short video runs again, but always to its end`() {
        assertEquals(12.seconds, quiet(6.seconds))
        assertEquals(12.seconds, quiet(4.seconds))
        assertEquals(6.seconds, quiet(2.seconds))
        assertEquals(1_500.milliseconds, quiet(500.milliseconds))
        assertEquals(8.seconds, quiet(4.seconds, photo = 10))
        assertEquals(12.seconds, quiet(4.seconds, mode = VideoMode.WHOLE))
    }

    @Test
    fun `videos stand alone and can be left out`() {
        val clip = VideoClip(File("v.video"), 5.seconds, hasSound = true)
        val photos = listOf("p1" to null, "v" to clip, "p2" to null).map { (id, video) ->
            Photo(id, "/A", File("$id.jpg"), null, null, PhotoOrientation.PORTRAIT, null, video = video)
        }
        val slides = SlidePlanner.slides(photos, pairPortraits = true).map { slide -> slide.photos.map { it.id } }
        assertEquals(listOf(listOf("p1", "p2"), listOf("v")), slides)
        fun chosen(mode: VideoMode) =
            PlaylistInput.of(SlideshowSettings(videos = mode), photos, folder = null, isWide = true)
                .chosen
                .map { it.id }
        assertEquals(listOf("p1", "p2"), chosen(VideoMode.OFF))
        assertEquals(listOf("p1", "v", "p2"), chosen(VideoMode.BEGINNING))
    }
}

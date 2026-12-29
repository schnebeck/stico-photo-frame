// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.VideoClip
import de.schnebeck.photoframe.domain.slideshow.Slide
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SlideClockTest {
    private val photo = slide("photo", video = null)
    private val video = slide("video", VideoClip(File("video"), 40.seconds, hasSound = true))
    private val settings = SlideshowSettings(displaySeconds = 30, transitionMillis = 1_000)
    private val shown = MutableStateFlow<Slide?>(photo)
    private val pace = MutableStateFlow(SlideshowPace(isPlaying = true, isInSight = true))
    private val sound = VideoSound()
    private var changes = 0
    private lateinit var clock: SlideClock

    private fun slide(id: String, video: VideoClip?) = Slide(
        listOf(Photo(id, "/A", File(id), null, null, PhotoOrientation.LANDSCAPE, null, video = video)),
    )

    /** Every change leads from the photo to the video and back. */
    private fun TestScope.start() {
        clock = SlideClock(sound) { currentTime }
        val next = {
            changes++
            shown.value = if (shown.value == photo) video else photo
        }
        backgroundScope.launch {
            clock.run(shown, flowOf(settings), pace, onHeard = next) {
                next()
                true
            }
        }
        sound.follow(backgroundScope, shown.map { it?.id }, listOf(pace.map { it.isInSight }))
        runCurrent()
    }

    private fun TestScope.pass(seconds: Int) {
        advanceTimeBy(seconds.seconds)
        runCurrent()
    }

    @Test
    fun `a video gives way after its beginning`() = runTest {
        start()
        assertEquals(31.seconds, clock.timer.value?.duration)
        pass(31)
        assertEquals(video, shown.value)
        assertEquals(16.seconds, clock.timer.value?.duration)
        pass(16)
        assertEquals(photo, shown.value)
    }

    @Test
    fun `with sound the video plays to its end, and afterwards it is quiet`() = runTest {
        shown.value = video
        start()
        pass(10)
        sound.start(video.id)
        pass(39)
        assertEquals(video, shown.value)
        assertEquals(40.seconds, clock.timer.value?.duration)
        sound.onEnded(video.id)
        runCurrent()
        assertEquals(photo, shown.value)
        assertNull(sound.slide.value)
    }

    @Test
    fun `a player that never reports its end does not stop the slideshow`() = runTest {
        shown.value = video
        start()
        sound.start(video.id)
        pass(46)
        assertEquals(photo, shown.value)
    }

    @Test
    fun `a page ends the sound, and the video goes on without it`() = runTest {
        shown.value = video
        start()
        sound.start(video.id)
        pass(5)
        pace.value = pace.value.copy(isInSight = false)
        runCurrent()
        assertNull(sound.slide.value)
        assertNull(clock.timer.value)
        pass(100)
        assertEquals(0, changes)
        pace.value = pace.value.copy(isInSight = true)
        runCurrent()
        assertNull(sound.slide.value)
        assertEquals(16.seconds, clock.timer.value?.duration)
    }

    @Test
    fun `a slideshow that stands still plays the sound once and stays`() = runTest {
        shown.value = video
        pace.value = SlideshowPace(isPlaying = false, isInSight = true)
        start()
        assertNull(clock.timer.value)
        sound.start(video.id)
        pass(40)
        sound.onEnded(video.id)
        pass(60)
        assertEquals(video, shown.value)
        assertNull(sound.slide.value)
    }
}

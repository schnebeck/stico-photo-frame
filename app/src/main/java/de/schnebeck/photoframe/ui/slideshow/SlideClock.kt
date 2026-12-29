// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import android.os.SystemClock
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.domain.slideshow.VideoTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withTimeoutOrNull

/** Whether the slideshow goes on by itself, and whether its photos can be seen at all. */
data class SlideshowPace(val isPlaying: Boolean, val isInSight: Boolean)

/** Gives each slide its time: a photo the chosen one, a video as long as it plays. */
class SlideClock(private val sound: VideoSound, private val clock: () -> Long = SystemClock::uptimeMillis) {
    private class Moment(
        val slide: Slide?,
        val slideshow: SlideshowSettings,
        val pace: SlideshowPace,
        val loud: String?,
    )

    private val mutableTimer = MutableStateFlow<SlideTimer?>(null)

    /** Null while the slideshow stands still. */
    val timer: StateFlow<SlideTimer?> = mutableTimer.asStateFlow()

    /**
     * Calls [onTimeOver] at the end of each slide; it returns whether the time begins anew if no other
     * slide follows. A video with sound plays to its end even in a slideshow that stands still, and
     * [onHeard] is called only if it runs.
     */
    suspend fun run(
        slide: Flow<Slide?>,
        slideshow: Flow<SlideshowSettings>,
        pace: Flow<SlideshowPace>,
        onHeard: () -> Unit,
        onTimeOver: suspend () -> Boolean,
    ) {
        val moments = combine(
            slide.distinctUntilChanged { old, new -> old?.id == new?.id },
            slideshow.distinctUntilChanged(),
            pace.distinctUntilChanged(),
            sound.slide,
            ::Moment,
        )
        moments.collectLatest { moment ->
            mutableTimer.value = null
            val shown = moment.slide
            val video = shown?.video
            when {
                shown == null || !moment.pace.isInSight -> Unit
                video != null && moment.loud == shown.id -> {
                    start(video.duration)
                    withTimeoutOrNull(video.duration + PATIENCE) { sound.awaitEnd(shown.id) }
                    if (moment.pace.isPlaying) {
                        onHeard()
                        // The next slide takes over here
                        delay(PATIENCE)
                    }
                    sound.stop()
                }
                moment.pace.isPlaying -> {
                    val time = timeOf(shown, moment.slideshow)
                    do {
                        start(time)
                        delay(time)
                    } while (onTimeOver())
                }
            }
        }
    }

    private fun start(time: Duration) {
        mutableTimer.value = SlideTimer(clock(), time)
    }

    companion object {
        /** For a player that starts late or never reports the end. */
        private val PATIENCE = 5.seconds

        /** Time of one slide together with its transition. */
        fun timeOf(slide: Slide, slideshow: SlideshowSettings): Duration {
            val photo = slideshow.displaySeconds.seconds
            val time = slide.video?.let { VideoTime.quiet(it.duration, photo, slideshow.videos) } ?: photo
            return time + slideshow.transitionMillis.milliseconds
        }
    }
}

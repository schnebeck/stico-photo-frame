// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import android.os.SystemClock
import de.schnebeck.photoframe.domain.info.DayPicture
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.model.BackgroundStyle
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.VideoClip
import de.schnebeck.photoframe.domain.slideshow.KenBurnsPlanner
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.day.DayScene
import de.schnebeck.photoframe.ui.day.DayScenePlayer
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide
import de.schnebeck.photoframe.ui.slideshow.SlideLoader
import de.schnebeck.photoframe.ui.slideshow.SlideTimer
import de.schnebeck.photoframe.ui.slideshow.Viewport
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A beat with everything needed to draw it. */
class DemoMoment(
    val tour: DemoTour,
    val index: Int,
    val slide: LoadedSlide,
    val previous: Slide,
    val next: Slide,
) {
    val beat: DemoBeat = tour.beat(index)
    val step: DemoStep = tour.steps[tour.stepOf(index)]

    /** The painted pictures together count as one round. */
    val place = RoundPlace(slide.slide.id, beat.pictures.first().ordinal + 1, DemoPicture.entries.size)
}

/** Runs through the beats of the demo until it is cancelled. */
class DemoPlayer(
    private val occasion: DemoOccasion,
    private val base: FrameSettings,
    private val quote: Quote?,
    private val loader: SlideLoader,
    private val album: DemoAlbum,
) {
    private val viewport = MutableStateFlow<Viewport?>(null)
    private val index = MutableStateFlow(0)
    private val isVisible = MutableStateFlow(true)
    private val mutablePlaying = MutableStateFlow(true)
    private val mutableMoment = MutableStateFlow<DemoMoment?>(null)
    private val mutableTimer = MutableStateFlow<SlideTimer?>(null)
    private val scenes = DayScenePlayer(REST_TIME, PICTURE_TIME)
    private val kenBurns = KenBurnsPlanner()

    val isPlaying: StateFlow<Boolean> = mutablePlaying.asStateFlow()

    /** Null until the pictures are painted. */
    val moment: StateFlow<DemoMoment?> = mutableMoment.asStateFlow()
    val timer: StateFlow<SlideTimer?> = mutableTimer.asStateFlow()
    val scene: StateFlow<DayScene?> = scenes.scene

    fun onViewportChanged(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            viewport.value = Viewport(width, height)
        }
    }

    fun onVisibleChanged(value: Boolean) {
        isVisible.value = value
    }

    fun onTogglePlaying() = mutablePlaying.update { !it }

    fun onNextStep() = move(DemoTour::nextStep)

    fun onPreviousStep() = move(DemoTour::previousStep)

    private fun move(target: DemoTour.(Int) -> Int) {
        val tour = moment.value?.tour ?: return
        index.update { tour.target(it) }
    }

    suspend fun run() {
        try {
            val photos = album.paint()
            val clip = album.clip()
            coroutineScope {
                launch { load(photos, clip) }
                launch { advance(photos) }
            }
        } finally {
            withContext(NonCancellable) { album.delete() }
        }
    }

    private suspend fun load(photos: Map<DemoPicture, Photo>, clip: VideoClip) =
        combine(viewport.filterNotNull(), index, ::Pair).collectLatest { (view, wanted) ->
            val tour = demoTour(occasion, base, view.isLandscape)
            val position = wanted.coerceAtMost(tour.size - 1)
            val loaded = load(tour, position, photos, clip, view)
            if (loaded == null) {
                delay(UNREADABLE_PAUSE)
                index.value = tour.next(position)
            } else {
                mutableMoment.value = loaded
            }
        }

    private suspend fun load(
        tour: DemoTour,
        position: Int,
        photos: Map<DemoPicture, Photo>,
        clip: VideoClip,
        view: Viewport,
    ): DemoMoment? {
        val beat = tour.beat(position)
        val isFavorite = (beat.cover as? DemoCover.Photos)?.isFavorite == true
        val slide = Slide(
            beat.pictures.map { picture ->
                val photo = photos.getValue(picture).copy(isFavorite = isFavorite)
                if (beat.isVideo) photo.copy(id = clip.file.path, video = clip) else photo
            },
        )
        val motion = moment.value?.slide?.takeIf { it.slide.id == slide.id }?.motion ?: kenBurns.next()
        val hasBackdrop = beat.settings.appearance.background == BackgroundStyle.ADAPTIVE_BLUR
        val loaded = loader.load(slide, view, motion, hasBackdrop) ?: return null
        val place = previews.indexOf(beat.pictures.first()).coerceAtLeast(0)
        fun neighbour(distance: Int) =
            Slide(listOf(photos.getValue(previews[(place + distance + previews.size) % previews.size])))
        return DemoMoment(tour, position, loaded, neighbour(-1), neighbour(1))
    }

    private suspend fun advance(photos: Map<DemoPicture, Photo>) {
        val isRunning = combine(isPlaying, isVisible) { playing, visible -> playing && visible }
        combine(moment.filterNotNull(), isRunning, ::Pair).collectLatest { (current, running) ->
            mutableTimer.value = null
            if (!running) {
                return@collectLatest
            }
            val duration = current.beat.seconds.seconds
            if (current.beat.isRunning) {
                mutableTimer.value = SlideTimer(SystemClock.uptimeMillis(), duration)
            }
            if (current.beat.cover == DemoCover.Quote) {
                val photo = photos.getValue(DemoPicture.MOUNTAINS)
                val about = DayPicture(photo.file, photo.caption, emptyList())
                scenes.play(quote, viewport.value?.let { loader.loadDayPicture(about, it) })
            } else {
                delay(duration)
            }
            index.value = current.tour.next(current.index)
        }
    }

    private companion object {
        /** The scene of the quote runs faster than on the frame. */
        val REST_TIME = 2.seconds
        val PICTURE_TIME = 4.seconds
        val UNREADABLE_PAUSE = 1.seconds

        /** Order in which the photo view pages through the pictures. */
        val previews = listOf(DemoPicture.VILLAGE, DemoPicture.SEA, DemoPicture.MOUNTAINS, DemoPicture.MEADOW)
    }
}

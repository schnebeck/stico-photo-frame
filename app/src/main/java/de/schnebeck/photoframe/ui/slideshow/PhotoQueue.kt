// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.slideshow.Playlist
import de.schnebeck.photoframe.domain.slideshow.PlaylistInput
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.common.Swipe
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** The slides in their order, with the photo a client wants to see and the one that waits below a page. */
class PhotoQueue(seed: Int = Random.nextInt()) {
    private val playlist = MutableStateFlow(Playlist(seed = seed))
    private val mutableWished = MutableStateFlow<Slide?>(null)

    /** Whether the current slide lies below a page and has not been seen yet. */
    private val isWaiting = MutableStateFlow(false)

    /** Photo a client wants to see now; it stands outside the order of the slideshow. */
    val wished: StateFlow<Slide?> = mutableWished.asStateFlow()

    val current: Flow<Slide?> = combine(playlist, wished) { list, wish -> wish ?: list.current }
        .distinctUntilChanged()

    /** The way in which a hand has turned to the current slide, or null if it came in time. */
    var swipe: Swipe? = null
        private set

    val upcoming: Slide?
        get() = playlist.value.upcoming

    fun onInput(input: PlaylistInput) = playlist.update { it.with(input) }

    fun wish(photo: Photo) {
        swipe = null
        mutableWished.value = Slide(listOf(photo))
    }

    fun next() {
        swipe = null
        goToNext()
    }

    private fun goToNext() {
        mutableWished.value = null
        playlist.update { it.next() }
    }

    private fun goToPrevious() {
        // The way back from a wished photo leads to the one before it
        if (mutableWished.getAndUpdate { null } == null) {
            playlist.update { it.previous() }
        }
    }

    /** The next slide waits below the page, if that still covers the display. */
    fun prepareNext(isCovered: Boolean) {
        next()
        isWaiting.value = isCovered
    }

    /** To be called when no page covers the current slide any more. */
    fun onUncovered() {
        isWaiting.value = false
    }

    /**
     * The current slide with the ones before and after what is on display. A page that covers the photos
     * stands between two slides itself, and the one below it is its neighbour on one side.
     */
    fun surroundings(isCovered: Flow<Boolean>): Flow<Surroundings> =
        combine(playlist, wished, isWaiting, isCovered) { list, wish, waiting, covered ->
            val before = if (wish == null) list.preceding else list.current
            val here = wish ?: list.current
            when {
                !covered -> Surroundings(here, before, list.upcoming)
                waiting -> Surroundings(here, before, here, isCovered = true)
                else -> Surroundings(here, here, list.upcoming, isCovered = true)
            }
        }

    /**
     * Where the slide with the id [shownId] stands in its round, or null for a wished photo. While the
     * current slide is still loading, the slide on display keeps its number.
     */
    fun placeOf(shownId: Flow<String?>): Flow<RoundPlace?> =
        combine(playlist, wished, shownId) { list, wish, id -> list.place.takeIf { wish == null } to id }
            .filter { (place, id) -> place == null || place.slideId == id }
            .map { (place, _) -> place }
            .distinctUntilChanged()

    /** Goes to one of the neighbours, by a swipe or by the button that leads the same way. */
    fun browse(swipe: Swipe, isCovered: Boolean) {
        val isBelow = isCovered && swipe.isForward == isWaiting.value
        // A slide that is already loaded appears while the playlist is still changing
        this.swipe = swipe
        when {
            isBelow -> Unit
            swipe.isForward -> goToNext()
            else -> goToPrevious()
        }
    }
}

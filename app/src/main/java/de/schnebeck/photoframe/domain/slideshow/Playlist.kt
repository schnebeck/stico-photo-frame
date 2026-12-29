// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.VideoMode
import de.schnebeck.photoframe.link.LinkLayout

/** Stands for the photos with a heart where a folder is chosen. */
const val FAVORITES_FOLDER = LinkLayout.FAVORITES

/** Everything that decides which slides exist and in which order they run. */
data class PlaylistInput(
    val photos: List<Photo>,
    val folder: String?,
    val shuffle: Boolean,
    val pairPortraits: Boolean,
    /** How often a photo with a heart appears in a shuffled round. */
    val favoriteWeight: Int = 1,
) {
    val chosen: List<Photo>
        get() = when (folder) {
            null -> photos
            FAVORITES_FOLDER -> photos.filter { it.isFavorite }
            else -> photos.filter { it.folder == folder }
        }

    fun copiesOf(photo: Photo): Int =
        if (photo.isFavorite && folder != FAVORITES_FOLDER) favoriteWeight.coerceAtLeast(1) else 1

    companion object {
        /** Two portraits only fit side by side on a wide display. Videos can be switched off. */
        fun of(settings: SlideshowSettings, photos: List<Photo>, folder: String?, isWide: Boolean) = PlaylistInput(
            photos = if (settings.videos == VideoMode.OFF) photos.filter { it.video == null } else photos,
            folder = folder,
            shuffle = settings.shuffle,
            pairPortraits = settings.pairPortraits && isWide,
            favoriteWeight = settings.favoriteWeight,
        )
    }
}

/** Position in an endless sequence of slides. A shuffled round shows every photo at least once. */
data class Playlist(
    private val input: PlaylistInput = PlaylistInput(emptyList(), null, shuffle = false, pairPortraits = false),
    private val seed: Int = 0,
    val slides: List<Slide> = emptyList(),
    private val index: Int = 0,
    /** The round before this one, for the way back. */
    private val earlier: Playlist? = null,
) {
    val current: Slide?
        get() = slides.getOrNull(index)

    /** Null without slides. */
    val place: RoundPlace?
        get() = current?.let { RoundPlace(it.id, index + 1, slides.size) }

    /** Slide after the current one; null if there is no other. */
    val upcoming: Slide?
        get() = if (slides.size > 1) next().current else null

    /** Slide before the current one; null if there is no other. */
    val preceding: Slide?
        get() = if (slides.size > 1) previous().current else null

    /** Rebuilds the slides and stays at the photo on display if it is still there. */
    fun with(newInput: PlaylistInput): Playlist {
        val chosen = newInput.chosen
        val shown = if (newInput.shuffle) shownPhotos(chosen) else emptyList()
        val shownSlides = SlidePlanner.slides(shown, newInput.pairPortraits)
        val ahead = if (newInput.shuffle) PhotoOrder(seed, newInput::copiesOf).rest(chosen, shown) else chosen
        val newSlides = shownSlides + SlidePlanner.slides(ahead, newInput.pairPortraits)
        val position = if (newInput.shuffle) positionAfter(shownSlides, newSlides) else positionIn(newSlides)
        return Playlist(newInput, seed, newSlides, position)
    }

    /** Moves on; after the last slide a new round starts, in a new order if shuffled. */
    fun next(): Playlist {
        if (index + 1 < slides.size) {
            return copy(index = index + 1)
        }
        if (!input.shuffle || slides.size <= 1) {
            return copy(index = 0)
        }
        val nextSeed = PhotoOrder.seedAfter(seed)
        val nextSlides = SlidePlanner.slides(nextRound(nextSeed), input.pairPortraits)
        return Playlist(input, nextSeed, nextSlides, earlier = copy(earlier = null))
    }

    fun previous(): Playlist = when {
        index > 0 -> copy(index = index - 1)
        earlier != null -> earlier
        else -> copy(index = slides.lastIndex.coerceAtLeast(0))
    }

    /** The latest of the slides shown so far that has the photo on display, or the first one ahead. */
    private fun positionAfter(shownSlides: List<Slide>, newSlides: List<Slide>): Int {
        val photoOnDisplay = current?.photos?.first()?.id
        val position = shownSlides.indexOfLast { slide -> slide.photos.any { it.id == photoOnDisplay } }
        return when {
            position >= 0 -> position
            shownSlides.size < newSlides.size -> shownSlides.size
            else -> 0
        }
    }

    /** The slide with the photo on display, or with the first photo after it that is still there. */
    private fun positionIn(newSlides: List<Slide>): Int {
        val positions = newSlides
            .flatMapIndexed { position, slide -> slide.photos.map { it.id to position } }
            .toMap()
        return slides.asSequence()
            .drop(index)
            .flatMap { it.photos }
            .firstNotNullOfOrNull { positions[it.id] }
            ?: 0
    }

    /** Photos of this round up to the current one, in the order in which they were shown. */
    private fun shownPhotos(available: List<Photo>): List<Photo> {
        val byId = available.associateBy { it.id }
        val first = if (input.shuffle) 0 else index
        return slides.drop(first).take(index + 1 - first)
            .flatMap { it.photos }
            .mapNotNull { byId[it.id] }
    }

    private fun nextRound(seed: Int): List<Photo> {
        val recent = slides.takeLast(PhotoOrder.partOf(slides.size)).flatMap { it.photos }
        return PhotoOrder(seed, input::copiesOf).round(input.chosen, recent)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation

/** Turns photos into slides and joins portraits to pairs. */
object SlidePlanner {
    /**
     * With [pairPortraits], each portrait takes the next other portrait of the order to its side. A video
     * stands alone, because nobody can follow two pictures at once.
     */
    fun slides(photos: List<Photo>, pairPortraits: Boolean): List<Slide> {
        if (!pairPortraits) {
            return photos.map { Slide(listOf(it)) }
        }
        val slides = mutableListOf<Slide>()
        var openPosition = -1
        for (photo in photos) {
            val partner = slides.getOrNull(openPosition)?.photos?.first()
            val canPair = photo.orientation == PhotoOrientation.PORTRAIT && photo.video == null
            if (!canPair || photo.id == partner?.id) {
                slides += Slide(listOf(photo))
            } else if (openPosition < 0) {
                openPosition = slides.size
                slides += Slide(listOf(photo))
            } else {
                slides[openPosition] = Slide(slides[openPosition].photos + photo)
                openPosition = -1
            }
        }
        return slides
    }
}

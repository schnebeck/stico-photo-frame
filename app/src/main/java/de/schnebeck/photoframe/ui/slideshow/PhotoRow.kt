// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.runtime.Immutable
import de.schnebeck.photoframe.domain.slideshow.Slide

/** A slide in the order of the slideshow, with the ones a hand can turn to from what is on display. */
data class Surroundings(
    val current: Slide? = null,
    val previous: Slide? = null,
    val next: Slide? = null,
    /** Whether a page stands in the place of the current slide. */
    val isCovered: Boolean = false,
)

/** What stands side by side while the controls are up: the photo on display and its neighbours. */
@Immutable
data class PhotoRow(val slide: LoadedSlide? = null, val around: Surroundings = Surroundings()) {
    /** False while the photo on display is still the one before the current slide, which is loading. */
    val isComplete: Boolean
        get() = slide == null || slide.slide.id == around.current?.id
}

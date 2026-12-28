// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import de.schnebeck.photoframe.domain.model.AppearanceSettings
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.TransitionStyle
import de.schnebeck.photoframe.ui.calendar.CalendarPages
import de.schnebeck.photoframe.ui.controls.PhotoLift

/** Part of the width a slide moves during the subtle slide transition. */
private const val SLIDE_DISTANCE_DIVISOR = 10

/** Time of the change from photo to photo while the controls are up. */
private const val LEAF_MILLIS = 250

/**
 * Shows the current slide and changes to the next one with the chosen transition. With [pages], the
 * photo lies on the page of a calendar. While the controls are up, whoever leafs through the photos
 * does not have to wait for a slow transition.
 */
@Composable
fun SlideStage(
    shown: LoadedSlide,
    slideshow: SlideshowSettings,
    appearance: AppearanceSettings,
    pages: CalendarPages?,
    isMoving: Boolean,
    lift: PhotoLift,
) {
    val border = pages?.paper ?: borderColor(appearance)
    val ground = if (slideshow.transition == TransitionStyle.DIP_TO_BLACK) Color.Black else border
    AnimatedContent(
        targetState = shown,
        modifier = Modifier.fillMaxSize().background(ground),
        transitionSpec = {
            if (lift.progress() > 0f) {
                transitionFor(TransitionStyle.CROSSFADE, LEAF_MILLIS)
            } else {
                transitionFor(slideshow.transition, slideshow.transitionMillis)
            }
        },
        contentKey = { it.slide.id },
        label = "slide",
    ) { slide ->
        val area = remember(slide, pages) { pages?.layoutFor(slide)?.photo }
        SlideView(slide, slideshow, appearance, border, area, isMoving, lift, remember(slide, pages, lift) {
            lift.shiftOf(slide, pages)
        })
    }
}

fun borderColor(appearance: AppearanceSettings): Color {
    val opaque = 0xFF000000 or appearance.borderColor.toLong()
    return Color(opaque)
}

private fun transitionFor(style: TransitionStyle, millis: Int): ContentTransform = when (style) {
    // The old slide stays opaque below the new one, so the brightness does not drop in between
    TransitionStyle.CROSSFADE -> ContentTransform(
        targetContentEnter = fadeIn(tween(millis, easing = LinearEasing)),
        initialContentExit = fadeOut(snap(delayMillis = millis)),
        sizeTransform = null,
    )
    TransitionStyle.DIP_TO_BLACK -> ContentTransform(
        targetContentEnter = fadeIn(tween(millis / 2, delayMillis = millis / 2)),
        initialContentExit = fadeOut(tween(millis / 2)),
        sizeTransform = null,
    )
    TransitionStyle.SUBTLE_SLIDE -> ContentTransform(
        targetContentEnter = slideInHorizontally(tween(millis, easing = EaseInOutCubic)) {
            it / SLIDE_DISTANCE_DIVISOR
        } + fadeIn(tween(millis)),
        initialContentExit = slideOutHorizontally(tween(millis, easing = EaseInOutCubic)) {
            -it / SLIDE_DISTANCE_DIVISOR
        } + fadeOut(tween(millis)),
        sizeTransform = null,
    )
}

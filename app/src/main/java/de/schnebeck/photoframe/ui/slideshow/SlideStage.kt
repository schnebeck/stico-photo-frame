// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import de.schnebeck.photoframe.domain.model.AppearanceSettings
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.TransitionStyle
import de.schnebeck.photoframe.ui.calendar.CalendarPages
import de.schnebeck.photoframe.ui.controls.PhotoLift
import de.schnebeck.photoframe.ui.video.rememberPlayback

/** Part of the width a slide moves during the subtle slide transition. */
private const val SLIDE_DISTANCE_DIVISOR = 10

/** The same for a slide that follows a swipe. */
private const val SWIPE_DISTANCE_DIVISOR = 4

/** Time of the change from photo to photo after a swipe and while the controls are up. */
private const val LEAF_MILLIS = 250

/**
 * Shows the current slide and changes to the next one with the chosen transition. With [pages], the
 * photo lies on the page of a calendar. Whoever leafs through the photos does not have to wait for a
 * slow transition: the slide moves the way of the hand, or, if the controls are [isTurning] the photos
 * themselves, changes out of sight. The symbol for the sound of a video stands in the [soundCorner].
 */
@Composable
fun SlideStage(
    shown: LoadedSlide,
    slideshow: SlideshowSettings,
    appearance: AppearanceSettings,
    pages: CalendarPages?,
    isMoving: Boolean,
    lift: PhotoLift,
    isTurning: Boolean,
    soundCorner: Alignment,
) {
    val border = borderColor(appearance)
    val ground = if (slideshow.transition == TransitionStyle.DIP_TO_BLACK) Color.Black else border
    AnimatedContent(
        targetState = shown,
        modifier = Modifier.fillMaxSize().background(ground),
        transitionSpec = {
            val swipe = targetState.swipe
            when {
                isTurning -> EnterTransition.None togetherWith ExitTransition.None
                lift.progress() > 0f -> transitionFor(TransitionStyle.CROSSFADE, LEAF_MILLIS)
                swipe != null -> slideBy(swipe.step, SWIPE_DISTANCE_DIVISOR, LEAF_MILLIS, EaseOutCubic)
                else -> transitionFor(slideshow.transition, slideshow.transitionMillis)
            }
        },
        contentKey = { it.slide.id },
        label = "slide",
    ) { slide ->
        val layout = remember(slide, pages) { pages?.layoutFor(slide) }
        val shift = remember(slide, pages, lift) { lift.shiftOf(slide, pages) }
        val video = VideoStage(rememberPlayback(slide.slide.id, isMoving), soundCorner)
        SlideView(slide, slideshow, appearance, border, layout, isMoving, lift, shift, video, hasPhotos = !isTurning)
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
    TransitionStyle.SUBTLE_SLIDE -> slideBy(step = 1, SLIDE_DISTANCE_DIVISOR, millis, EaseInOutCubic)
}

/** The new slide comes in from the right with a [step] of 1, from the left with -1. */
private fun slideBy(step: Int, divisor: Int, millis: Int, easing: Easing) = ContentTransform(
    targetContentEnter = slideInHorizontally(tween(millis, easing = easing)) { step * it / divisor } +
        fadeIn(tween(millis)),
    initialContentExit = slideOutHorizontally(tween(millis, easing = easing)) { -step * it / divisor } +
        fadeOut(tween(millis)),
    sizeTransform = null,
)

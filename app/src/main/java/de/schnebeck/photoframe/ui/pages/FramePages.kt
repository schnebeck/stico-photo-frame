// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlin.time.Duration
import kotlinx.coroutines.delay

/** The page above the photos and what a hand has done with it. */
class PageView(
    val open: OpenPage?,
    /** The open page, or the last one while it goes away. */
    val shown: OpenPage?,
    val touches: PageTouches,
) {
    /** Whether the controls stand around what is on display. */
    val hasControls: Boolean
        get() = open != null && open.canHaveControls && touches.hasMenu
}

@Composable
fun rememberPageView(open: OpenPage?): PageView {
    var latest by remember { mutableStateOf(open) }
    if (open != null && open != latest) {
        latest = open
    }
    val shown = latest
    val touches = remember(shown) { PageTouches(startsWithMenu = shown?.isPicture != true) }
    return PageView(open, shown, touches)
}

/**
 * Shows a page above the slideshow, and above it the [controls]. Reports when nobody has touched the
 * display for the time of the page.
 */
@Composable
fun FramePageLayer(
    view: PageView,
    pageTime: Duration,
    onTouch: () -> Unit,
    onTimeOver: () -> Unit,
    controls: @Composable () -> Unit,
    content: @Composable (OpenPage) -> Unit,
) {
    val endTurn by rememberUpdatedState(onTimeOver)
    val open = view.open
    val touches = view.touches
    LaunchedEffect(open, touches.count, pageTime) {
        val time = open?.openTime(pageTime)
        val menuTime = open?.menuTime
        if (time != null) {
            delay(time)
            endTurn()
        } else if (menuTime != null && touches.hasMenu) {
            // A scene goes on without the menu and ends by itself
            delay(menuTime)
            touches.hideMenu()
        }
    }
    val fadeMillis = view.shown?.fadeMillis?.takeIf { touches.count == 0 } ?: OpenPage.FADE_MILLIS
    AnimatedVisibility(
        visible = open != null,
        enter = EnterTransition.None,
        // The layer waits until page and controls have gone away, each in its own manner
        exit = fadeOut(snap(delayMillis = maxOf(fadeMillis, OpenPage.LIFT_MILLIS))),
    ) {
        Box(Modifier.fillMaxSize().pageTouches(touches, isOpen = open != null, onTouch)) {
            // Every opening has a content of its own, even if the same page is open already
            AnimatedContent(
                targetState = view.shown,
                modifier = Modifier.animateEnterExit(fadeIn(tween(fadeMillis)), fadeOut(tween(fadeMillis))),
                transitionSpec = { turn(initialState, targetState) },
                label = "page",
            ) { turned ->
                // With equal sizes, no page grows out of the corner while it covers the other one
                Box(Modifier.fillMaxSize()) { turned?.let { content(it) } }
            }
            controls()
        }
    }
}

/**
 * Between two pages that come by themselves the new one covers the old one slowly, like a photo. A
 * page that takes the place of a picture covers it, too. From page to page, the buttons stay in place.
 */
private fun turn(old: OpenPage?, new: OpenPage?): ContentTransform {
    fun cover(millis: Int) = fadeIn(tween(millis)) togetherWith fadeOut(snap(delayMillis = millis))
    return when {
        old == null || new == null -> EnterTransition.None togetherWith ExitTransition.None
        old.isAutomatic && new.isAutomatic -> cover(new.fadeMillis)
        new.page == FramePage.Photos -> EnterTransition.None togetherWith fadeOut(tween(OpenPage.FADE_MILLIS))
        old.canHaveControls || new.isPicture -> cover(OpenPage.FADE_MILLIS)
        else -> EnterTransition.None togetherWith ExitTransition.None
    }
}

/** Lets only the first of several quick taps through, for buttons that change what they do. */
class SteadyTaps {
    private var last = 0L

    fun once(action: () -> Unit): () -> Unit = {
        val now = SystemClock.uptimeMillis()
        if (now - last >= GUARD_MILLIS) {
            action()
        }
        last = now
    }
}

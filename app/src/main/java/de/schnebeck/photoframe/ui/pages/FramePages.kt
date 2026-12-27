// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlin.time.Duration
import kotlinx.coroutines.delay

/** Shows a page above the slideshow and closes it when nobody has touched it for its time. */
@Composable
fun FramePageLayer(
    open: OpenPage?,
    pageTime: Duration,
    onTouch: () -> Unit,
    onClose: () -> Unit,
    content: @Composable (FramePage) -> Unit,
) {
    val close by rememberUpdatedState(onClose)
    // The page stays on display while it fades out
    var latest by remember { mutableStateOf(open) }
    if (open != null && open != latest) {
        latest = open
    }
    val shown = latest
    val touches = remember(shown) { PageTouches(startsWithMenu = shown?.startsWithMenu == true) }
    LaunchedEffect(open, touches.count, pageTime) {
        val time = open?.openTime(pageTime, isTouched = touches.count > 0)
        val menuTime = open?.menuTime
        if (time != null) {
            delay(time)
            close()
        } else if (menuTime != null && touches.hasMenu) {
            // A scene goes on without the menu and ends by itself
            delay(menuTime)
            touches.hideMenu()
        }
    }
    val fade = tween<Float>(shown?.fadeMillis ?: OpenPage.FADE_MILLIS)
    AnimatedVisibility(visible = open != null, enter = fadeIn(fade), exit = fadeOut(fade)) {
        Box(Modifier.fillMaxSize().pageTouches(touches, isOpen = open != null, onTouch)) {
            CompositionLocalProvider(LocalPageMenu provides touches.hasMenu) {
                shown?.let { content(it.page) }
            }
        }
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

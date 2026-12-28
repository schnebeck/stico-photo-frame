// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.OpenPage
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Whether the page stands among the photos and covers the one below it. */
fun OpenPage?.isCovering(): Boolean = this?.isPicture == true

/** Turns the photos and the pages among them, by button, by swipe and in time. */
class Leafing(
    private val scope: CoroutineScope,
    private val queue: PhotoQueue,
    private val pages: PageDirector,
) {
    private var preparation: Job? = null

    /** Shows the photo before or after what is on display, together with the controls. */
    fun onBrowse(isForward: Boolean) {
        leaf(isForward, swipe = null)
        showControls()
    }

    /**
     * Turns to what comes before or after, be it a photo or the next part of a page. The controls stay
     * if there are any; without them, the photo appears in its full size.
     */
    fun onSwipe(swipe: Swipe, hasControls: Boolean) {
        if (!hasControls && pages.turn(swipe)) {
            return
        }
        leaf(swipe.isForward, swipe)
        if (hasControls) {
            showControls()
        } else {
            pages.close()
        }
    }

    /** The next photo waits below the page, once this has covered the current one. */
    fun prepareBelowPage() {
        preparation = scope.launch {
            delay(OpenPage.AUTOMATIC_FADE_MILLIS.milliseconds)
            queue.prepareNext(isCovered = pages.page.value.isCovering())
        }
    }

    private fun leaf(isForward: Boolean, swipe: Swipe?) {
        preparation?.cancel()
        queue.browse(isForward, isCovered = pages.page.value.isCovering(), swipe)
    }

    private fun showControls() {
        if (pages.page.value?.page != FramePage.Photos) {
            pages.open(FramePage.Photos)
        }
    }
}

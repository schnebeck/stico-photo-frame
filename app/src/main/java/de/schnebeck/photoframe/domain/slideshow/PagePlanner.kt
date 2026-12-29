// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

/** Page of a photo calendar: a window with the photo in it, and the panel with calendar and other information. */
data class PageLayout(
    val photo: PageArea,
    /** Belongs to the photo; what the photo leaves free in it shows the ground. */
    val window: PageArea,
    val panel: PageArea,
    /** The panel is below the photo; otherwise it is on the left of it. */
    val isPanelBelow: Boolean,
)

/**
 * Divides the display in the same way for every photo, so that the information keeps its place. With a
 * [stripHeight], the panel is a strip of this height below the photo.
 */
class PagePlanner(private val stripHeight: Float? = null) {
    /** [ratio] is the width of the photo divided by its height. */
    fun plan(width: Float, height: Float, ratio: Float): PageLayout {
        val isBelow = stripHeight != null || height > width
        if (isBelow) {
            val photoHeight = height - (stripHeight ?: (height * PANEL_SHARE_OF_HEIGHT))
            val window = PageArea(0f, 0f, width, photoHeight)
            return PageLayout(window.fit(ratio), window, PageArea(0f, photoHeight, width, height - photoHeight), true)
        }
        val panelWidth = width * PANEL_SHARE_OF_WIDTH
        val window = PageArea(panelWidth, 0f, width - panelWidth, height)
        return PageLayout(window.fit(ratio), window, PageArea(0f, 0f, panelWidth, height), false)
    }

    private companion object {
        const val PANEL_SHARE_OF_WIDTH = 1f / 4

        /** Time, weather and month stand side by side here and need more than a quarter. */
        const val PANEL_SHARE_OF_HEIGHT = 1f / 3
    }
}

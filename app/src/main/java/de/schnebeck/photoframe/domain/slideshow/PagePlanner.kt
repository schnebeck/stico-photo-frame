// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

/** Part of the display; all values of a layout have the same unit. */
data class PageArea(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/** Page of a photo calendar: the photo and the panel with calendar and other information. */
data class PageLayout(
    val photo: PageArea,
    val panel: PageArea,
    /** The panel is below the photo; otherwise it is on the left of it. */
    val isPanelBelow: Boolean,
)

/** Divides the display so that the photo gets as large as possible. */
class PagePlanner(
    /** Smallest width of a panel on the left. */
    private val minPanelWidth: Float,
    /** Smallest height of a panel below the photo. */
    private val minPanelHeight: Float,
    /** Free space around the photo. */
    private val margin: Float,
    /** Whether the panel is a strip below the photo that keeps its smallest height. */
    private val isStrip: Boolean = false,
) {
    /** [ratio] is the width of the photo divided by its height. */
    fun plan(width: Float, height: Float, ratio: Float): PageLayout {
        val below = withPanelBelow(width, height, ratio)
        if (isStrip) {
            return below
        }
        val left = withPanelOnTheLeft(width, height, ratio)
        return if (below.photo.width > left.photo.width) below else left
    }

    private fun withPanelOnTheLeft(width: Float, height: Float, ratio: Float): PageLayout {
        val unused = width - 2 * margin - (height - 2 * margin) * ratio
        val panel = panelSize(unused, minPanelWidth, width * MAX_WIDTH_SHARE)
        return PageLayout(
            photo = fit(PageArea(panel, 0f, width - panel, height), ratio),
            panel = PageArea(0f, 0f, panel, height),
            isPanelBelow = false,
        )
    }

    private fun withPanelBelow(width: Float, height: Float, ratio: Float): PageLayout {
        val unused = height - 2 * margin - (width - 2 * margin) / ratio
        val panel = panelSize(if (isStrip) 0f else unused, minPanelHeight, height * MAX_HEIGHT_SHARE)
        return PageLayout(
            photo = fit(PageArea(0f, 0f, width, height - panel), ratio),
            panel = PageArea(0f, height - panel, width, panel),
            isPanelBelow = true,
        )
    }

    /** The panel takes what the photo leaves free, within limits. */
    private fun panelSize(unused: Float, minimum: Float, maximum: Float): Float =
        unused.coerceIn(minOf(minimum, maximum), maximum)

    /** Largest area of the wanted format in the middle of [space]. */
    private fun fit(space: PageArea, ratio: Float): PageArea {
        val maxWidth = space.width - 2 * margin
        val maxHeight = space.height - 2 * margin
        val width = minOf(maxWidth, maxHeight * ratio)
        val height = width / ratio
        return PageArea(
            left = space.left + (space.width - width) / 2,
            top = space.top + (space.height - height) / 2,
            width = width,
            height = height,
        )
    }

    private companion object {
        const val MAX_WIDTH_SHARE = 0.5f
        const val MAX_HEIGHT_SHARE = 0.62f
    }
}

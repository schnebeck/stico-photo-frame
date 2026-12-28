// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PageStyle

/** Width of the photo compared with that of each neighbour on a wide display. */
private const val PHOTO_WIDTH = 2.2f

/** Part of the height of the photo a neighbour beside it may take, so that nobody confuses the two. */
private const val NEIGHBOUR_HEIGHT = 0.68f

/** Height of the photo compared with that of its neighbours on a display in portrait format. */
private const val PHOTO_HEIGHT = 2.2f

/**
 * Division of the display while the controls are up. At the top there are the photo and its
 * neighbours, on a wide display beside it and otherwise below it. Under them follow the bar for the
 * photo and the shelf with the pages.
 */
@Immutable
class ControlsPlan(private val width: Dp, private val height: Dp, colors: PageColors) {
    val style = PageStyle.of(width, height, colors)
    val shelfStyle = PageStyle.of(width, height, colors.onShelf())

    /** Entries of the shelf side by side. */
    val shelfColumns: Int = if (style.isWide) Int.MAX_VALUE else NARROW_SHELF_COLUMNS
    private val shelfRows = if (style.isWide) 1 else NARROW_SHELF_ROWS

    /** Both bars with the space around their buttons. */
    val barsHeight: Dp = (style.buttonHeight + style.gap) * (1 + shelfRows) + style.gap

    /** Width of the outer parts of the bar for the photo; they stand below the neighbours. */
    val sideWidth: Dp = (width - style.padding * 2 - style.gap * 2) / (2 + PHOTO_WIDTH)

    private val textHeight = style.captionHeight
    private val innerWidth = width - style.padding * 2
    private val top = style.gap

    /** Height for photo and neighbours, without the line of text and the space around it. */
    private val pictureHeight = height - barsHeight - top - textHeight - style.gap

    private val photoHeight = if (style.isWide) {
        pictureHeight
    } else {
        (pictureHeight - style.gap) * (PHOTO_HEIGHT / (1 + PHOTO_HEIGHT))
    }

    /** Space for the photo, of which it takes what its format allows. */
    val photo: PageArea = if (style.isWide) {
        area(style.padding + sideWidth + style.gap, top, innerWidth - (sideWidth + style.gap) * 2, photoHeight)
    } else {
        area(style.padding, top, innerWidth, photoHeight)
    }

    /** Line below the photo. */
    val text: PageArea = area(style.padding, top + photoHeight + style.gap / 2, innerWidth, textHeight)

    val previous: PageArea = neighbour(isNext = false)
    val next: PageArea = neighbour(isNext = true)

    /** Line with the name below the picture of a neighbour; on a wide display it has none. */
    val labelHeight: Dp = style.smallIcon

    /** Space for the pictures of the neighbours. */
    val previousPicture: PageArea = pictureIn(previous)
    val nextPicture: PageArea = pictureIn(next)

    private fun neighbour(isNext: Boolean): PageArea {
        if (style.isWide) {
            val left = if (isNext) width - style.padding - sideWidth else style.padding
            val height = photoHeight * NEIGHBOUR_HEIGHT
            return area(left, top + (photoHeight - height) / 2, sideWidth, height)
        }
        val half = (innerWidth - style.gap) / 2
        val left = if (isNext) style.padding + half + style.gap else style.padding
        val above = top + photoHeight + textHeight + style.gap
        return area(left, above, half, height - barsHeight - above - style.gap)
    }

    private fun pictureIn(place: PageArea): PageArea {
        if (style.isWide) {
            return place
        }
        val inner = place.inset(style.gap.value / 2)
        return inner.copy(height = inner.height - labelHeight.value - style.gap.value / 2)
    }

    private fun area(left: Dp, top: Dp, width: Dp, height: Dp) =
        PageArea(left.value, top.value, width.value, height.value)

    private companion object {
        const val NARROW_SHELF_COLUMNS = 3
        const val NARROW_SHELF_ROWS = 2
    }
}

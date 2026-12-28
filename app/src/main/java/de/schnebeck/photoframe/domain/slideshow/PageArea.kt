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
) {
    /** Largest area in the middle of this one whose width is [ratio] times its height. */
    fun fit(ratio: Float): PageArea {
        val fittingWidth = minOf(width, height * ratio)
        val fittingHeight = fittingWidth / ratio
        return PageArea(
            left = left + (width - fittingWidth) / 2,
            top = top + (height - fittingHeight) / 2,
            width = fittingWidth,
            height = fittingHeight,
        )
    }

    /** Area on the way to [end]; the progress runs from 0, which is this area, to 1. */
    fun towards(end: PageArea, progress: Float) = PageArea(
        left = left + (end.left - left) * progress,
        top = top + (end.top - top) * progress,
        width = width + (end.width - width) * progress,
        height = height + (end.height - height) * progress,
    )

    fun inset(margin: Float) = PageArea(left + margin, top + margin, width - 2 * margin, height - 2 * margin)
}

/** Smallest area around all of them. */
fun List<PageArea>.bounds(): PageArea {
    val left = minOf { it.left }
    val top = minOf { it.top }
    val right = maxOf { it.left + it.width }
    val bottom = maxOf { it.top + it.height }
    return PageArea(left, top, right - left, bottom - top)
}

/**
 * Areas of the photos of a slide, side by side in [space] with a [gap] between them. A photo gets a
 * part of the width that suits its format if [sharesByRatio], otherwise all parts are equal.
 */
fun photoAreas(ratios: List<Float>, space: PageArea, gap: Float, sharesByRatio: Boolean): List<PageArea> {
    val shares = ratios.map { if (sharesByRatio) it else 1f }
    val unit = (space.width - gap * (ratios.size - 1)) / shares.sum()
    var left = space.left
    return ratios.mapIndexed { index, ratio ->
        val cell = PageArea(left, space.top, unit * shares[index], space.height)
        left += cell.width + gap
        cell.fit(ratio)
    }
}

/**
 * Moves and scales everything on the display, so that in the end [from] is as large as [space] allows
 * and stands in the middle of it. The progress runs from 0, where nothing has moved, to 1.
 */
class AreaShift(private val from: PageArea, space: PageArea) {
    private val to = space.fit(from.width / from.height)

    fun scale(progress: Float): Float = between(1f, to.width / from.width, progress)

    /** Distance the left edge of the display has to move. */
    fun left(progress: Float): Float = between(from.left, to.left, progress) - from.left * scale(progress)

    fun top(progress: Float): Float = between(from.top, to.top, progress) - from.top * scale(progress)

    /** Where a part of the display lies in the end. */
    fun moved(area: PageArea): PageArea {
        val scale = scale(1f)
        return PageArea(
            left = left(1f) + area.left * scale,
            top = top(1f) + area.top * scale,
            width = area.width * scale,
            height = area.height * scale,
        )
    }

    private fun between(start: Float, end: Float, progress: Float): Float = start + (end - start) * progress
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.ui.geometry.Offset
import kotlin.random.Random

/**
 * Stroke of a text marker across a square with the edge 1, as a hand draws it: it rises a little, its
 * edges are uneven, and a second, shorter pass lies over the first one. The same [seed] always gives
 * the same stroke.
 */
class MarkerStroke(seed: Int) {
    private val random = Random(seed)
    private val rise = random.between(0.02f, 0.12f)
    private val middle = random.between(0.47f, 0.53f)

    val firstPass: List<Offset> = band(
        from = random.between(-0.08f, 0f),
        to = random.between(1f, 1.08f),
        middle = middle,
        halfHeight = 0.36f,
    )
    val secondPass: List<Offset> = band(
        from = random.between(0.02f, 0.2f),
        to = random.between(0.85f, 1.04f),
        middle = middle + 0.12f,
        halfHeight = 0.2f,
    )

    /** Outline: the upper edge from left to right, then the lower one back. */
    private fun band(from: Float, to: Float, middle: Float, halfHeight: Float): List<Offset> {
        val shares = List(POINTS) { it / (POINTS - 1f) }
        val edge = { share: Float, side: Float ->
            Offset(
                x = from + (to - from) * share - side * TIP_SLANT,
                y = middle + rise * (0.5f - share) + side * halfHeight + random.between(-UNEVENNESS, UNEVENNESS),
            )
        }
        return shares.map { edge(it, -1f) } + shares.reversed().map { edge(it, 1f) }
    }

    private fun Random.between(from: Float, to: Float): Float = from + nextFloat() * (to - from)

    private companion object {
        const val POINTS = 5
        const val UNEVENNESS = 0.022f

        /** The tip of a marker is cut at an angle, so both ends of a stroke are slanted. */
        const val TIP_SLANT = 0.05f
    }
}

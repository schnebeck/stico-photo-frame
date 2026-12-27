// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Chooses a gentle camera movement with a random direction. */
class KenBurnsPlanner(private val random: Random = Random.Default) {
    fun next(): KenBurnsMotion {
        val angle = random.nextDouble(FULL_CIRCLE)
        val offsetX = (cos(angle) * MAX_PAN).toFloat()
        val offsetY = (sin(angle) * MAX_PAN).toFloat()
        val zoomsIn = KenBurnsMotion(MIN_SCALE, MAX_SCALE, 0f, 0f, offsetX, offsetY)
        return if (random.nextBoolean()) zoomsIn else zoomsIn.reversed()
    }

    private fun KenBurnsMotion.reversed() =
        KenBurnsMotion(endScale, startScale, endOffsetX, endOffsetY, startOffsetX, startOffsetY)

    companion object {
        const val MIN_SCALE = 1.0f
        const val MAX_SCALE = 1.12f

        /** Half of what the largest zoom adds, so that the pan never shows an additional edge. */
        const val MAX_PAN = (MAX_SCALE - MIN_SCALE) / 2
        private const val FULL_CIRCLE = 2 * Math.PI
    }
}

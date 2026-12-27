// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.image

/** Softens a small picture; three passes of a box filter come close to a Gaussian blur. */
object BoxBlur {
    private const val PASSES = 3
    private const val CHANNEL_MASK = 0xFF
    private const val OPAQUE = 0xFF shl 24
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8

    fun blur(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        require(pixels.size == width * height) { "Pixel count does not match the size" }
        var current = pixels
        repeat(PASSES) {
            current = pass(current, lines = height, length = width, lineStep = width, pixelStep = 1, radius)
            current = pass(current, lines = width, length = height, lineStep = 1, pixelStep = width, radius)
        }
        return current
    }

    /** Averages along one direction; pixels outside the picture repeat its edge. */
    private fun pass(
        source: IntArray,
        lines: Int,
        length: Int,
        lineStep: Int,
        pixelStep: Int,
        radius: Int,
    ): IntArray {
        val result = IntArray(source.size)
        val window = radius * 2 + 1
        for (line in 0 until lines) {
            val start = line * lineStep
            for (position in 0 until length) {
                var red = 0
                var green = 0
                var blue = 0
                for (offset in -radius..radius) {
                    val index = (position + offset).coerceIn(0, length - 1)
                    val pixel = source[start + index * pixelStep]
                    red += pixel shr RED_SHIFT and CHANNEL_MASK
                    green += pixel shr GREEN_SHIFT and CHANNEL_MASK
                    blue += pixel and CHANNEL_MASK
                }
                result[start + position * pixelStep] = OPAQUE or
                    (red / window shl RED_SHIFT) or
                    (green / window shl GREEN_SHIFT) or
                    (blue / window)
            }
        }
        return result
    }
}

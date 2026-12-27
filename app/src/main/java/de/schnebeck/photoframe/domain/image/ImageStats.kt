// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.image

/** Brightness range and mean saturation of a picture, all values from 0 to 1. */
data class ImageStats(
    val lumaLow: Float,
    val lumaHigh: Float,
    val saturation: Float,
)

/** Measures a small version of a picture. */
object ImageAnalyzer {
    private const val LEVELS = 256
    private const val MAX_LEVEL = 255f

    /** Share of the darkest and of the brightest pixels that do not count for the range. */
    private const val CLIPPED_SHARE = 0.02f
    private const val RED_WEIGHT = 0.2126f
    private const val GREEN_WEIGHT = 0.7152f
    private const val BLUE_WEIGHT = 0.0722f
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL_MASK = 0xFF

    /** [pixels] are ARGB values. */
    fun analyze(pixels: IntArray): ImageStats? {
        if (pixels.isEmpty()) {
            return null
        }
        val histogram = IntArray(LEVELS)
        var saturationSum = 0.0
        for (pixel in pixels) {
            val red = pixel shr RED_SHIFT and CHANNEL_MASK
            val green = pixel shr GREEN_SHIFT and CHANNEL_MASK
            val blue = pixel and CHANNEL_MASK
            val luma = RED_WEIGHT * red + GREEN_WEIGHT * green + BLUE_WEIGHT * blue
            histogram[luma.toInt().coerceIn(0, LEVELS - 1)]++
            val strongest = maxOf(red, green, blue)
            if (strongest > 0) {
                saturationSum += (strongest - minOf(red, green, blue)).toDouble() / strongest
            }
        }
        val clipped = (pixels.size * CLIPPED_SHARE).toInt()
        return ImageStats(
            lumaLow = levelAfter(histogram.asIterable(), clipped) / MAX_LEVEL,
            lumaHigh = (LEVELS - 1 - levelAfter(histogram.reversed(), clipped)) / MAX_LEVEL,
            saturation = (saturationSum / pixels.size).toFloat(),
        )
    }

    /** First index at which more than [count] pixels have been passed. */
    private fun levelAfter(histogram: Iterable<Int>, count: Int): Int {
        var passed = 0
        return histogram.indexOfFirst {
            passed += it
            passed > count
        }
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.image

/** Gentle contrast and saturation correction as a 4x5 colour matrix with offsets in 0..255. */
object EnhancementMatrix {
    private const val TARGET_RANGE = 0.94f
    private const val MAX_GAIN = 1.25f
    private const val MID_GREY = 0.5f

    /** Share by which the middle of the brightness range moves towards mid grey. */
    private const val CENTERING = 0.25f
    private const val MAX_OFFSET = 0.14f
    private const val TARGET_SATURATION = 0.38f
    private const val SATURATION_STRENGTH = 0.6f
    private const val MAX_SATURATION_FACTOR = 1.2f

    /** Below this saturation a picture counts as black and white and keeps its tone. */
    private const val MONOCHROME_SATURATION = 0.04f
    private const val MIN_RANGE = 0.05f
    private const val RED_WEIGHT = 0.2126f
    private const val GREEN_WEIGHT = 0.7152f
    private const val BLUE_WEIGHT = 0.0722f
    private const val CHANNEL_MAX = 255f

    fun of(stats: ImageStats): FloatArray {
        val range = (stats.lumaHigh - stats.lumaLow).coerceAtLeast(MIN_RANGE)
        val gain = (TARGET_RANGE / range).coerceIn(1f, MAX_GAIN)
        val middle = (stats.lumaHigh + stats.lumaLow) / 2
        val targetMiddle = middle + (MID_GREY - middle) * CENTERING
        val offset = (targetMiddle - middle * gain).coerceIn(-MAX_OFFSET, MAX_OFFSET) * CHANNEL_MAX
        val saturation = saturationFactor(stats.saturation)
        val red = RED_WEIGHT * (1 - saturation)
        val green = GREEN_WEIGHT * (1 - saturation)
        val blue = BLUE_WEIGHT * (1 - saturation)
        return floatArrayOf(
            gain * (red + saturation), gain * green, gain * blue, 0f, offset,
            gain * red, gain * (green + saturation), gain * blue, 0f, offset,
            gain * red, gain * green, gain * (blue + saturation), 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    private fun saturationFactor(saturation: Float): Float {
        if (saturation < MONOCHROME_SATURATION) {
            return 1f
        }
        val missing = (TARGET_SATURATION - saturation).coerceAtLeast(0f)
        return (1f + missing * SATURATION_STRENGTH).coerceAtMost(MAX_SATURATION_FACTOR)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.image

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EnhancementTest {
    private fun grey(level: Int) = (0xFF shl 24) or (level shl 16) or (level shl 8) or level

    /** Applies the matrix to one grey level. */
    private fun apply(matrix: FloatArray, level: Float) = (matrix[0] + matrix[1] + matrix[2]) * level + matrix[4]

    @Test
    fun `measures the brightness range without outliers`() {
        val pixels = IntArray(1000) { index -> if (index < 5) grey(255) else grey(50 + index % 101) }
        val stats = ImageAnalyzer.analyze(pixels)!!
        assertEquals(0.2f, stats.lumaLow, 0.03f)
        assertEquals(0.58f, stats.lumaHigh, 0.03f)
        assertEquals(0f, stats.saturation)
    }

    @Test
    fun `measures saturation`() {
        assertEquals(1f, ImageAnalyzer.analyze(IntArray(10) { 0xFFFF0000.toInt() })!!.saturation)
        assertNull(ImageAnalyzer.analyze(IntArray(0)))
    }

    @Test
    fun `a balanced picture stays as it is`() {
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        assertArrayEquals(identity, EnhancementMatrix.of(ImageStats(0.02f, 0.98f, 0.5f)), 0.001f)
    }

    @Test
    fun `a dull picture gets more contrast within limits`() {
        val matrix = EnhancementMatrix.of(ImageStats(0.35f, 0.65f, 0.1f))
        val range = apply(matrix, 0.65f * 255) - apply(matrix, 0.35f * 255)
        assertEquals(1.25f, range / (0.3f * 255), 0.01f)
        assertTrue(matrix[0] > matrix[5])
    }

    @Test
    fun `a dark picture gets brighter but not washed out`() {
        val matrix = EnhancementMatrix.of(ImageStats(0f, 0.4f, 0.3f))
        assertTrue(apply(matrix, 0.4f * 255) > 0.4f * 255)
        assertTrue(apply(matrix, 0f) in 0f..(0.14f * 255))
    }

    @Test
    fun `black and white pictures stay neutral`() {
        val matrix = EnhancementMatrix.of(ImageStats(0.2f, 0.7f, 0.01f))
        assertEquals(0f, matrix[1], 0.0001f)
    }
}

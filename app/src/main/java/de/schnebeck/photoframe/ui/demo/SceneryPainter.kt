// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Paints calm landscapes from a few shapes. All places and sizes are shares of the picture. */
class SceneryPainter(private val canvas: Canvas) {
    private val width = canvas.width.toFloat()
    private val height = canvas.height.toFloat()
    private val unit = minOf(width, height)
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)

    fun sky(top: Int, bottom: Int) = canvas.drawRect(0f, 0f, width, height, gradient(0f, height, top, bottom))

    /** Sun or moon in its own light. */
    fun disc(x: Float, y: Float, radius: Float, color: Int) {
        val size = radius * unit
        val halo = Paint(Paint.ANTI_ALIAS_FLAG)
        halo.shader = RadialGradient(
            x * width, y * height, size * HALO_SIZE, faded(color, HALO_ALPHA), faded(color, 0), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(x * width, y * height, size * HALO_SIZE, halo)
        canvas.drawCircle(x * width, y * height, size, plain(color))
    }

    fun stars(seed: Int, color: Int) {
        val random = Random(seed)
        repeat(STARS) {
            val size = unit * (0.001f + 0.002f * random.nextFloat())
            canvas.drawCircle(random.nextFloat() * width, random.nextFloat() * height * 0.6f, size, plain(color))
        }
    }

    fun cloud(x: Float, y: Float, size: Float, color: Int) {
        val radius = size * unit
        val left = x * width - 2f * radius
        // One outline, so that the parts of a thin cloud do not shine through each other
        val outline = Path()
        outline.addRoundRect(
            RectF(left, y * height - radius * 0.4f, left + 4f * radius, y * height + radius * 0.25f),
            radius * 0.3f, radius * 0.3f, Path.Direction.CW,
        )
        for ((shift, share) in listOf(-1.5f to 0.55f, -0.6f to 0.85f, 0.4f to 1f, 1.4f to 0.6f)) {
            val circle = Path()
            val top = y * height - share * radius / 2
            circle.addCircle(x * width + shift * radius, top, share * radius, Path.Direction.CW)
            outline.op(circle, Path.Op.UNION)
        }
        canvas.drawPath(outline, plain(color))
    }

    /** Line of hills from the height [base] down to the lower edge; [swing] is the height of the hills. */
    fun hills(base: Float, swing: Float, seed: Int, top: Int, bottom: Int) {
        val random = Random(seed)
        val waves = listOf(1.1f to 1f, 2.7f to 0.45f, 6.3f to 0.16f).map { (count, share) ->
            Triple(count * (0.8f + 0.4f * random.nextFloat()), share, random.nextFloat() * 2 * PI.toFloat())
        }
        val path = Path()
        path.moveTo(0f, height)
        for (step in 0..HILL_STEPS) {
            val x = step / HILL_STEPS.toFloat()
            val wave = waves.map { (count, share, phase) -> share * sin(2 * PI.toFloat() * count * x + phase) }.sum()
            path.lineTo(x * width, (base - swing * wave / 2) * height)
        }
        path.lineTo(width, height)
        path.close()
        canvas.drawPath(path, gradient((base - swing) * height, height, top, bottom))
    }

    /** Water below the height [top] with the light of a sun above [lightAt]. */
    fun water(top: Float, near: Int, far: Int, lightAt: Float, light: Int) {
        canvas.drawRect(0f, top * height, width, height, gradient(top * height, height, far, near))
        val random = Random(LIGHT_SEED)
        repeat(LIGHT_LINES) { line ->
            val depth = line / LIGHT_LINES.toFloat()
            val y = (top + (1 - top) * depth) * height
            val length = unit * (0.05f + 0.22f * depth) * (0.5f + random.nextFloat())
            val x = lightAt * width + unit * 0.1f * depth * (random.nextFloat() - 0.5f)
            val thickness = unit * (0.002f + 0.006f * depth)
            canvas.drawRoundRect(
                RectF(x - length / 2, y, x + length / 2, y + thickness), thickness, thickness,
                plain(faded(light, (LIGHT_ALPHA * (1 - depth * 0.7f)).toInt())),
            )
        }
    }

    fun shape(color: Int, vararg corners: Pair<Float, Float>) {
        val path = Path()
        corners.forEachIndexed { index, (x, y) ->
            if (index == 0) path.moveTo(x * width, y * height) else path.lineTo(x * width, y * height)
        }
        path.close()
        canvas.drawPath(path, plain(color))
    }

    fun box(left: Float, top: Float, right: Float, bottom: Float, color: Int) =
        canvas.drawRect(left * width, top * height, right * width, bottom * height, plain(color))

    fun circle(x: Float, y: Float, radius: Float, color: Int) =
        canvas.drawCircle(x * width, y * height, radius * unit, plain(color))

    fun oval(x: Float, y: Float, halfWidth: Float, halfHeight: Float, color: Int) {
        val (across, down) = halfWidth * unit to halfHeight * unit
        canvas.drawOval(
            RectF(x * width - across, y * height - down, x * width + across, y * height + down), plain(color),
        )
    }

    private fun plain(color: Int): Paint = brush.also {
        it.shader = null
        it.color = color
    }

    private fun gradient(from: Float, to: Float, first: Int, last: Int) = Paint(Paint.DITHER_FLAG).also {
        it.shader = LinearGradient(0f, from, 0f, to, first, last, Shader.TileMode.CLAMP)
    }

    private fun faded(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    private companion object {
        const val HALO_SIZE = 4.5f
        const val HALO_ALPHA = 150
        const val STARS = 140
        const val HILL_STEPS = 160
        const val LIGHT_LINES = 26
        const val LIGHT_ALPHA = 210
        const val LIGHT_SEED = 5
    }
}

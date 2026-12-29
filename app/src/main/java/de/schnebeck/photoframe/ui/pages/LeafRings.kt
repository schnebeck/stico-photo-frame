// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate

private val Hole = Color(0xFF3A0B08)
private val WireEdge = Color(0xFF4A4F54)
private val WireBody = Color(0xFFA9AFB4)
private val WireShine = Color(0xFFF1F3F4)

/** Parts of the thickness of the wire. */
private const val BODY_SHARE = 0.7f
private const val SHINE_SHARE = 0.22f
private const val SHINE_OFFSET = 0.12f

/** A hole is wider than the wire that runs through it. */
private const val HOLE_SHARE = 0.85f

/** The wire leans to one side, as the turns of a spiral do. */
private const val LEAN_DEGREES = -8f

/** Spiral of wire that holds the leaves: it comes out of the holes and runs over the upper edge. */
@Composable
fun LeafRings(style: PageStyle, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(style.ringRise + style.ringDepth + style.ringWire)) {
        val count = (size.width / style.ringDistance.toPx()).toInt().coerceAtLeast(1)
        val distance = size.width / count
        val wire = style.ringWire.toPx()
        repeat(count) { index ->
            val hole = Offset((index + 0.5f) * distance, (style.ringRise + style.ringDepth).toPx())
            drawCircle(Hole, radius = wire * HOLE_SHARE, center = hole)
            rotate(LEAN_DEGREES, pivot = hole) { drawWire(hole, wire) }
        }
    }
}

/** One wire from its [hole] straight up, made of three rods, each narrower and brighter than the one below. */
private fun DrawScope.drawWire(hole: Offset, wire: Float) {
    drawRod(WireEdge, hole, wire, wire)
    drawRod(WireBody, hole, wire, wire * BODY_SHARE)
    drawRod(WireShine, hole - Offset(wire * SHINE_OFFSET, 0f), wire, wire * SHINE_SHARE)
}

private fun DrawScope.drawRod(color: Color, hole: Offset, wire: Float, width: Float) {
    val margin = (wire - width) / 2
    val top = margin
    val bottom = hole.y + wire / 2 - margin
    drawRoundRect(color, Offset(hole.x - width / 2, top), Size(width, bottom - top), CornerRadius(width / 2))
}

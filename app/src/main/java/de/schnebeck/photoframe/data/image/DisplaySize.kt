// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.image

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display

/** Physical size of the built-in display. */
object DisplaySize {
    /** Pictures for larger displays would not fit into the memory of a small device. */
    private const val MAX_EDGE = 2_560
    private const val FALLBACK_EDGE = 1_280

    fun longEdge(context: Context): Int {
        val manager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val mode = manager.getDisplay(Display.DEFAULT_DISPLAY)?.mode ?: return FALLBACK_EDGE
        return maxOf(mode.physicalWidth, mode.physicalHeight).coerceAtMost(MAX_EDGE)
    }
}

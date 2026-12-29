// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

/** Part of a page that answers swipes itself, so that they do not turn the whole page. */
@Stable
class SwipeZone {
    private var pagePlace: LayoutCoordinates? = null
    private var partPlace: LayoutCoordinates? = null

    /** Belongs to the element that turns the page. */
    val page = Modifier.onGloballyPositioned { pagePlace = it }

    /** Belongs to the part. Without it on display, the whole page turns. */
    val part = Modifier.onGloballyPositioned { partPlace = it }

    /** Whether a finger that begins at [position] on the page means the part. */
    fun covers(position: Offset): Boolean {
        val whole = pagePlace?.takeIf { it.isAttached } ?: return false
        val own = partPlace?.takeIf { it.isAttached } ?: return false
        return whole.localBoundingBoxOf(own).contains(position)
    }
}

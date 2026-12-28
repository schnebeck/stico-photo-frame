// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide
import de.schnebeck.photoframe.ui.slideshow.PhotoRow

/** Long enough to follow the photos with the eyes. */
private const val TURN_MILLIS = 500

/** Progress from which on a photo is so close to its place that the small one can take over. */
private const val LANDING = 0.995f

/**
 * All photos around the controls move one place further: the neighbour becomes the large photo, the large
 * one becomes the other neighbour, and at the edges one photo leaves and another one arrives. A page in the
 * place of the photo has no place in the row: it goes away, and only one side moves.
 */
@Stable
class PhotoTurn(
    val from: PhotoRow,
    val to: PhotoRow,
    /** The large photo so far, or null if a page stood in its place. */
    val old: LoadedSlide?,
    val new: LoadedSlide,
    val isForward: Boolean,
) {
    private val way = Animatable(0f)

    /** From 0, where the photos stand as before, to 1 at their new places. */
    val progress: Float
        get() = way.value

    /** From 0 to 1 on the last bit of the way. */
    val landing: Float
        get() = ((progress - LANDING) / (1f - LANDING)).coerceIn(0f, 1f)

    var isRunning by mutableStateOf(true)
        private set

    suspend fun run() {
        way.animateTo(1f, tween(TURN_MILLIS, easing = EaseInOutCubic))
        isRunning = false
    }

    companion object {
        /** Null if no hand has turned the photos, or if a page covers them now. */
        fun between(from: PhotoRow, to: PhotoRow): PhotoTurn? {
            val new = to.slide?.takeUnless { to.around.isCovered } ?: return null
            val old = from.slide.takeUnless { from.around.isCovered }
            val isForward = when {
                // Beside a page, the photo below it may already be the next one
                from.around.isCovered -> from.sideOf(new)
                old == null || old.slide.id == new.slide.id -> null
                else -> new.swipe?.isForward
            }
            return isForward?.let { PhotoTurn(from, to, old, new, it) }
        }

        /** Whether the photo stood on the side of the next one, or null if it was no neighbour. */
        private fun PhotoRow.sideOf(photo: LoadedSlide): Boolean? = when (photo.slide.id) {
            around.next?.id -> true
            around.previous?.id -> false
            else -> null
        }
    }
}

/** Follows the [row]. Returns the turn that is under way while the controls are all the way up, or null. */
@Composable
fun rememberPhotoTurn(row: PhotoRow, hasControls: Boolean, lift: () -> Float): PhotoTurn? {
    val last = remember { arrayOf(row) }
    val turn = remember(row.slide?.slide?.id, row.around.isCovered) {
        val isUp = hasControls && Snapshot.withoutReadObservation(lift) == 1f
        if (isUp) PhotoTurn.between(last[0], row) else null
    }
    SideEffect { last[0] = row }
    LaunchedEffect(turn) { turn?.run() }
    return turn?.takeIf { hasControls && it.isRunning }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.calendar.place
import de.schnebeck.photoframe.ui.common.PhotoThumbnail
import de.schnebeck.photoframe.ui.pages.ButtonText
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.PageStyle
import de.schnebeck.photoframe.ui.pages.tile

private const val CHANGE_MILLIS = 250

/** Progress of the lift at which they start, so that the photo has made room before they arrive. */
private const val ARRIVAL_START = 0.4f

/** One of the places beside or below the photo. */
private class Side(val isNext: Boolean, val button: PageArea, val picture: PageArea, displayWidth: Float) {
    /** Distance to a place outside of the display. */
    val wayOut: Float = if (isNext) displayWidth - button.left else -(button.left + button.width)
}

/** A small photo that belongs to a [side] and is [distance] ways out away from it. */
private class SmallPhoto(
    val slide: Slide,
    val side: Side,
    val distance: () -> Float = { 0f },
    val isVisible: () -> Boolean = { true },
)

/**
 * The photos before and after the one on display. They come in from the edges with the [lift] and lead
 * there. During a [turn] they move along with the large photos.
 */
@Composable
fun Neighbours(
    content: ControlsContent,
    plan: ControlsPlan,
    width: Dp,
    lift: () -> Float,
    turn: PhotoTurn?,
    actions: FrameActions,
) {
    val sides = remember(plan, width) {
        Side(false, plan.previous, plan.previousPicture, width.value) to
            Side(true, plan.next, plan.nextPicture, width.value)
    }
    val (left, right) = sides
    val away = { 1f - ((lift() - ARRIVAL_START) / (1f - ARRIVAL_START)).coerceAtLeast(0f) }
    if (content.previous != null) {
        SideButton(left, plan, Modifier.shifted(left, away)) { actions.browse(isForward = false) }
    }
    if (content.next != null) {
        SideButton(right, plan, Modifier.shifted(right, away)) { actions.browse(isForward = true) }
    }
    val photos = if (turn == null) {
        listOfNotNull(
            content.previous?.let { SmallPhoto(it, left, away) },
            content.next?.let { SmallPhoto(it, right, away) },
        )
    } else {
        photosDuring(turn, left, right)
    }
    // A photo keeps its picture while it changes its part
    photos.forEach { photo ->
        key(photo.slide.id) { Pictures(photo, plan.style) { turn == null && lift() == 1f } }
    }
}

/**
 * The photo that was large lands in the end where its small picture already waits. If a page stood in the
 * middle, the photo on that side stays where it is.
 */
private fun photosDuring(turn: PhotoTurn, left: Side, right: Side): List<SmallPhoto> {
    val before = turn.from.around
    val after = turn.to.around
    val (leaving, landing, arriving) = if (turn.isForward) {
        Triple(before.previous, after.previous, after.next)
    } else {
        Triple(before.next, after.next, after.previous)
    }
    val (goal, origin) = if (turn.isForward) left to right else right to left
    val hasPage = turn.old == null
    return listOfNotNull(
        leaving?.takeUnless { hasPage }?.let { SmallPhoto(it, goal, distance = { turn.progress }) },
        landing?.let { SmallPhoto(it, goal, isVisible = { hasPage || turn.landing > 0f }) },
        arriving?.let { SmallPhoto(it, origin, distance = { 1f - turn.progress }) },
    )
}

private fun Modifier.shifted(side: Side, distance: () -> Float): Modifier =
    graphicsLayer { translationX = (side.wayOut * distance()).dp.toPx() }

@Composable
private fun Pictures(photo: SmallPhoto, style: PageStyle, fadesIn: () -> Boolean) {
    val presence = remember { Animatable(if (Snapshot.withoutReadObservation(fadesIn)) 0f else 1f) }
    LaunchedEffect(presence) { presence.animateTo(1f, tween(CHANGE_MILLIS)) }
    val place = Modifier.place(photo.side.picture).shifted(photo.side, photo.distance)
    Row(
        place.graphicsLayer { alpha = if (photo.isVisible()) presence.value else 0f },
        horizontalArrangement = Arrangement.spacedBy(style.gap / 2),
    ) {
        photo.slide.photos.forEach { PhotoThumbnail(it, Modifier.weight(1f).fillMaxHeight(), description = null) }
    }
}

/**
 * The place itself is the button. On a wide display another button in the bar says where it leads; in
 * portrait format there is none, so the name stands below the picture.
 */
@Composable
private fun SideButton(side: Side, plan: ControlsPlan, modifier: Modifier, onClick: () -> Unit) {
    val style = plan.style
    val label = stringResource(if (side.isNext) R.string.action_next else R.string.action_previous)
    val place = Modifier.place(side.button).then(modifier)
    if (style.isWide) {
        Spacer(place.clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label })
        return
    }
    Box(place.tile(style, onClick).padding(style.gap / 2), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.height(plan.labelHeight),
            horizontalArrangement = Arrangement.spacedBy(style.gap / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!side.isNext) {
                Icon(painterResource(R.drawable.ic_previous), null, Modifier.size(style.smallIcon), style.colors.text)
            }
            ButtonText(label, style.button)
            if (side.isNext) {
                Icon(painterResource(R.drawable.ic_next), null, Modifier.size(style.smallIcon), style.colors.text)
            }
        }
    }
}

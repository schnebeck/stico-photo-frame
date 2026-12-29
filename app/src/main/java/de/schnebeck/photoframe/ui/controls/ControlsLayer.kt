// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoDateMode
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.calendar.CalendarPages
import de.schnebeck.photoframe.ui.calendar.place
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.overlay.captionOf
import de.schnebeck.photoframe.ui.pages.ButtonText
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.swallowTouches
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide
import de.schnebeck.photoframe.ui.theme.FrameColors

/** What the controls belong to. */
class ControlsContent(
    /** Null while a page stands in the place of the photo. */
    val slide: LoadedSlide?,
    val previous: Slide?,
    val next: Slide?,
    val isPlaying: Boolean,
    val hasNews: Boolean,
    val hasQuote: Boolean,
) {
    /** Whether the slide is a video with something to hear. */
    val hasSound: Boolean get() = slide?.slide?.video?.hasSound == true

    fun photoAt(index: Int): Photo? = slide?.slide?.photos?.let { it[index.coerceIn(it.indices)] }
}

/**
 * The controls around the photo, which itself belongs to the slideshow below them. The bars rise from
 * the lower edge and the neighbours come in from the sides as [lift] approaches 1. During a [turn] all
 * photos are on their way here, and the slideshow leaves the place of the photo free.
 */
@Composable
fun ControlsLayer(
    content: ControlsContent,
    settings: FrameSettings,
    lift: () -> Float,
    actions: FrameActions,
    onEnlarge: () -> Unit,
    startsAsking: Boolean = false,
    turn: PhotoTurn? = null,
) {
    val paper = settings.appearance.paper
    val choice = remember(content.slide?.slide?.id, startsAsking) { PhotoChoice(startsAsking) }
    // Taps beside the buttons end here and do not reach the slideshow
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) { swallowTouches() }) {
        val plan = remember(maxWidth, maxHeight, paper) { ControlsPlan(maxWidth, maxHeight, PageColors.of(paper)) }
        val targets = rememberTargets(settings, maxWidth, maxHeight)
        val areas = remember(content.slide, targets) { targets.of(content.slide) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = lift() }) {
            if (turn == null) {
                Targets(areas, choice, plan, onEnlarge)
            }
            if (content.slide != null) {
                PhotoText(content, choice, plan)
            }
        }
        if (choice.isAsking && !plan.style.isWide) {
            val place = listOf(plan.previous, plan.next).let { (one, other) ->
                one.copy(width = other.left + other.width - one.left)
            }
            Box(Modifier.place(place), contentAlignment = Alignment.Center) {
                HideQuestion(plan.style, isVideo = content.photoAt(0)?.video != null)
            }
        } else {
            Neighbours(content, plan, maxWidth, lift, turn, actions)
        }
        turn?.let { TurningPhotos(it, plan, settings.appearance.autoEnhance, targets::of) }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(plan.barsHeight)
                .graphicsLayer { translationY = size.height * (1f - lift()) }
                .background(plan.style.colors.ground),
            verticalArrangement = Arrangement.spacedBy(plan.style.gap),
        ) {
            PhotoBar(content, choice, plan, actions)
            PageShelf(content, plan, actions)
        }
    }
}

/** Where photos, or a page in their place, have come to rest. */
private class PhotoTargets(
    private val lift: PhotoLift,
    private val pages: CalendarPages?,
    private val width: Dp,
    private val height: Dp,
) {
    fun of(slide: LoadedSlide?): List<PageArea> {
        if (slide == null) {
            return listOf(lift.pageShift.moved(PageArea(0f, 0f, width.value, height.value)))
        }
        val shift = lift.shiftOf(slide, pages)
        return lift.areasOf(slide, pages).map(shift::moved)
    }
}

@Composable
private fun rememberTargets(settings: FrameSettings, width: Dp, height: Dp): PhotoTargets {
    val lift = rememberPhotoLift(width, height, settings.appearance.paper) { 1f }
    return remember(settings, lift) { PhotoTargets(lift, CalendarPages.of(width, height, settings), width, height) }
}

/** A tap makes the photo large again. Of a pair, the one the buttons act on has a frame; the other can be chosen. */
@Composable
private fun Targets(areas: List<PageArea>, choice: PhotoChoice, plan: ControlsPlan, onEnlarge: () -> Unit) {
    val label = stringResource(R.string.page_back)
    areas.forEachIndexed { index, area ->
        val isChosen = index == choice.index
        val isMarked = isChosen && areas.size > 1
        val frame = if (isMarked) Modifier.border(plan.style.chosenBorder, FrameColors.Brass) else Modifier
        Spacer(
            Modifier
                .place(area)
                .then(frame)
                .clickable(onClickLabel = label.takeIf { isChosen }, role = Role.Button) {
                    if (isChosen) onEnlarge() else choice.index = index
                },
        )
    }
}

@Composable
private fun PhotoText(content: ControlsContent, choice: PhotoChoice, plan: ControlsPlan) {
    val separator = stringResource(R.string.overlay_caption_separator)
    val photo = content.photoAt(choice.index) ?: return
    val isPair = (content.slide?.pictures?.size ?: 0) > 1
    val text = if (isPair) {
        stringResource(R.string.photo_pair_hint)
    } else {
        captionOf(photo, PhotoDateMode.ALWAYS, rememberClockFormats(), separator).orEmpty()
    }
    Box(Modifier.place(plan.text), contentAlignment = Alignment.Center) {
        ButtonText(text, plan.style.tileHint.copy(textAlign = TextAlign.Center), maxLines = 1)
    }
}

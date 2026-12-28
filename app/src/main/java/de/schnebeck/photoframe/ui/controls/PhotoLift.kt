// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.domain.model.CalendarPaper
import de.schnebeck.photoframe.domain.slideshow.AreaShift
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.domain.slideshow.bounds
import de.schnebeck.photoframe.domain.slideshow.photoAreas
import de.schnebeck.photoframe.ui.calendar.CalendarPages
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide
import de.schnebeck.photoframe.ui.slideshow.PairGap

/** Before the page gets smaller; half of the line lies outside of it. */
private val EdgeWidth = 8.dp

/**
 * Makes room for the controls. What is on display stays there and only gets smaller, so that nobody
 * loses sight of it. The progress runs from 0, where the photo is as large as possible, to 1.
 */
@Immutable
class PhotoLift(
    private val display: PageArea,
    /** Where the photo goes. */
    private val space: PageArea,
    /** Colour of everything around the smaller photo. */
    val ground: Color,
    /** Line around a smaller page. */
    val edge: Color,
    val progress: () -> Float,
) {
    /** The way of a page that fills the display. */
    val pageShift = AreaShift(display, space)

    /** The way of the photos of a slide. With [pages], they lie on the page of a calendar. */
    fun shiftOf(slide: LoadedSlide, pages: CalendarPages?) = AreaShift(areasOf(slide, pages).bounds(), space)

    /** Where the photos of a slide lie while they are large. */
    fun areasOf(slide: LoadedSlide, pages: CalendarPages?): List<PageArea> {
        val onPage = pages?.layoutFor(slide)?.photo
        val ratios = slide.pictures.map { it.ratio }
        return photoAreas(ratios, onPage ?: display, PairGap.value, sharesByRatio = onPage != null)
    }
}

@Composable
fun rememberPhotoLift(width: Dp, height: Dp, paper: CalendarPaper, progress: () -> Float): PhotoLift {
    val latest = rememberUpdatedState(progress)
    return remember(width, height, paper) {
        val colors = PageColors.of(paper)
        val display = PageArea(0f, 0f, width.value, height.value)
        PhotoLift(display, ControlsPlan(width, height, colors).photo, colors.ground, colors.button) { latest.value() }
    }
}

/** Moves and scales the content of an element that fills the display. */
fun Modifier.lifted(shift: AreaShift, progress: () -> Float): Modifier = graphicsLayer {
    val now = progress()
    transformOrigin = TransformOrigin(0f, 0f)
    scaleX = shift.scale(now)
    scaleY = shift.scale(now)
    translationX = shift.left(now).dp.toPx()
    translationY = shift.top(now).dp.toPx()
}

/**
 * A page that stands among the photos like one of them makes room for the controls in the same way. A line
 * around it shows where the page ends, because its paper has the colour of the ground.
 */
@Composable
fun LiftedPage(paper: CalendarPaper, progress: () -> Float, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val lift = rememberPhotoLift(maxWidth, maxHeight, paper, progress)
        Box(Modifier.fillMaxSize().background(lift.ground)) {
            val place = Modifier.fillMaxSize().lifted(lift.pageShift, lift.progress)
            Box(place.edge(lift.edge, lift.progress)) { content() }
        }
    }
}

private fun Modifier.edge(color: Color, progress: () -> Float): Modifier = drawWithContent {
    drawContent()
    drawRect(color, alpha = progress(), style = Stroke(EdgeWidth.toPx()))
}

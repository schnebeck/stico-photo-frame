// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.domain.slideshow.PageLayout
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.ui.calendar.CalendarPages
import de.schnebeck.photoframe.ui.calendar.CalendarPanel
import de.schnebeck.photoframe.ui.calendar.place
import de.schnebeck.photoframe.ui.controls.rememberPhotoLift
import de.schnebeck.photoframe.ui.overlay.OverlayLayer

/** All letters are sized to the display; a larger system font would push them out of their fields. */
private const val FONT_SCALE = 1f

/** The information is gone before the photo, on its way to the smaller place, lies where it stood. */
private const val INFORMATION_SPEED = 2.5f

/** Letters keep the size the layout has chosen for them. */
@Composable
fun FixedLetters(content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalDensity provides Density(LocalDensity.current.density, FONT_SCALE),
    content = content,
)

/**
 * Photo with the information beside, below or above it; [empty] takes the place of a missing photo. As
 * [lift] approaches 1, the photo makes room for the controls and the information goes away. While the
 * photos are [isTurning] above it, their place stays free.
 */
@Composable
fun FrameView(
    slide: LoadedSlide?,
    place: RoundPlace?,
    settings: FrameSettings,
    timer: SlideTimer?,
    isMoving: Boolean,
    modifier: Modifier = Modifier,
    lift: () -> Float = { 0f },
    isTurning: Boolean = false,
    empty: @Composable (Modifier) -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val pages = remember(maxWidth, maxHeight, settings) { CalendarPages.of(maxWidth, maxHeight, settings) }
        val layout = remember(pages, slide) { pages?.layoutFor(slide) }
        val photoLift = rememberPhotoLift(maxWidth, maxHeight, settings.appearance.paper, lift)
        if (slide == null) {
            empty(if (layout == null) Modifier else Modifier.place(layout.photo))
        } else {
            SlideStage(slide, settings.slideshow, settings.appearance, pages, isMoving, photoLift, isTurning)
        }
        val photos = slide?.slide?.photos.orEmpty()
        val information = Modifier.graphicsLayer { alpha = (1f - lift() * INFORMATION_SPEED).coerceAtLeast(0f) }
        if (pages == null || layout == null) {
            Box(information) { OverlayLayer(settings.overlays, photos, place) }
            RunningLine(timer, Modifier.align(Alignment.BottomStart))
        } else {
            Box(information) {
                CalendarPanel(layout, pages, settings.overlays, place, settings.slideshow.transitionMillis)
                OverlayLayer(settings.overlays.captionOnly(), photos, place, Modifier.place(layout.photo))
            }
            RunningLine(timer, Modifier.place(lineBelowPhoto(layout, maxWidth.value, maxHeight.value)))
        }
    }
}

/** Lower edge of the part of the display that belongs to the photo. */
private fun lineBelowPhoto(layout: PageLayout, width: Float, height: Float): PageArea {
    val line = RunningLineHeight.value
    val panel = layout.panel
    return if (layout.isPanelBelow) {
        PageArea(left = 0f, top = panel.top - line, width = width, height = line)
    } else {
        PageArea(left = panel.width, top = height - line, width = width - panel.width, height = line)
    }
}

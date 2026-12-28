// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import de.schnebeck.photoframe.domain.slideshow.AreaShift
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.domain.slideshow.bounds
import de.schnebeck.photoframe.ui.slideshow.LoadedPicture
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide

/** A photo between its place in the middle and that of a neighbour. */
private class Traveller(
    val picture: LoadedPicture,
    val middle: PageArea,
    val beside: PageArea,
    /** Colour correction, which only the large photo has. */
    val filter: ColorFilter?,
)

/** The photos of a [turn] that change places with a neighbour, in the picture quality of the large one. */
@Composable
fun TurningPhotos(turn: PhotoTurn, plan: ControlsPlan, isEnhanced: Boolean, areasOf: (LoadedSlide) -> List<PageArea>) {
    fun travellers(slide: LoadedSlide, side: PageArea): List<Traveller> {
        val areas = areasOf(slide)
        val shift = AreaShift(areas.bounds(), side)
        return slide.pictures.mapIndexed { index, picture ->
            val filter = picture.enhancement?.takeIf { isEnhanced }?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
            Traveller(picture, areas[index], shift.moved(areas[index]), filter)
        }
    }
    val sides = listOf(plan.previousPicture, plan.nextPicture)
    val (goal, origin) = if (turn.isForward) sides else sides.reversed()
    val leaving = remember(turn, plan, isEnhanced) { turn.old?.let { travellers(it, goal) }.orEmpty() }
    val arriving = remember(turn, plan, isEnhanced) { travellers(turn.new, origin) }
    Canvas(Modifier.fillMaxSize()) {
        leaving.forEach { draw(it, distance = turn.progress, alpha = 1f - turn.landing) }
        arriving.forEach { draw(it, distance = 1f - turn.progress, alpha = 1f) }
    }
}

/** With a growing [distance] from the middle the photo gets smaller and loses its colour correction. */
private fun DrawScope.draw(photo: Traveller, distance: Float, alpha: Float) {
    val area = photo.middle.towards(photo.beside, distance)
    val image = photo.picture.image
    val pixels = density
    withTransform({
        translate(area.left * pixels, area.top * pixels)
        scale(area.width * pixels / image.width, area.height * pixels / image.height, Offset.Zero)
    }) {
        drawImage(image, alpha = alpha)
        photo.filter?.let { drawImage(image, alpha = alpha * (1f - distance), colorFilter = it) }
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import de.schnebeck.photoframe.domain.image.BoxBlur
import de.schnebeck.photoframe.domain.image.EnhancementMatrix
import de.schnebeck.photoframe.domain.info.DayPicture
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.slideshow.KenBurnsMotion
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.day.LoadedDayPicture
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A decoded photo with the colour correction that fits it. */
@Immutable
class LoadedPicture(
    val photo: Photo,
    val image: ImageBitmap,
    val enhancement: FloatArray?,
) {
    val ratio: Float
        get() = image.width.toFloat() / image.height
}

/** A slide that can be drawn without waiting. */
@Immutable
class LoadedSlide(
    val slide: Slide,
    val pictures: List<LoadedPicture>,
    val motion: KenBurnsMotion,
    val backdrop: ImageBitmap?,
    /** The way in which a hand has turned to the slide, or null if it came in time. */
    val swipe: Swipe? = null,
) {
    /** Width of the pictures side by side divided by their height. */
    val ratio: Float
        get() = pictures.map { it.ratio }.sum()

    fun broughtBy(swipe: Swipe?) = LoadedSlide(slide, pictures, motion, backdrop, swipe)
}

data class Viewport(val width: Int, val height: Int) {
    val isLandscape: Boolean
        get() = width > height
}

/** Decodes slides in the size of the display. */
class SlideLoader(private val context: Context, private val imageLoader: ImageLoader) {
    /** Returns null if one of the files cannot be read. */
    suspend fun load(
        slide: Slide,
        viewport: Viewport,
        motion: KenBurnsMotion,
        withBackdrop: Boolean,
    ): LoadedSlide? {
        val pictures = slide.photos.map { photo ->
            val image = decode(photo.file, viewport.partFor(slide)) ?: return null
            // The correction does not reach a moving picture, and a jump of the colours would be worse than none
            val stats = photo.stats.takeIf { photo.video == null }
            LoadedPicture(photo, image.asImageBitmap(), stats?.let(EnhancementMatrix::of))
        }
        val backdrop = if (withBackdrop) createBackdrop(slide.photos.first().file) else null
        return LoadedSlide(slide, pictures, motion, backdrop)
    }

    /** Brings the pictures of a slide into the memory cache. */
    suspend fun preload(slide: Slide, viewport: Viewport) {
        slide.photos.forEach { decode(it.file, viewport.partFor(slide)) }
    }

    /** Returns null if the file cannot be read. */
    suspend fun loadDayPicture(picture: DayPicture, viewport: Viewport): LoadedDayPicture? {
        val image = decode(picture.file, viewport) ?: return null
        val stretch = viewport.width.toFloat() * image.height / (viewport.height.toFloat() * image.width)
        val fillsDisplay = stretch in 1 / MAX_CROP..MAX_CROP
        val backdrop = if (fillsDisplay) null else createBackdrop(picture.file)
        return LoadedDayPicture(picture, image.asImageBitmap(), backdrop, fillsDisplay)
    }

    private fun Viewport.partFor(slide: Slide) = copy(width = width / slide.photos.size)

    private suspend fun decode(file: File, space: Viewport): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(file)
            .size(space.width, space.height)
            .scale(Scale.FIT)
            .build()
        return imageLoader.execute(request).image?.toBitmap()
    }

    /** Small blurred version that fills the area around the photo when scaled up. */
    private suspend fun createBackdrop(file: File): ImageBitmap? {
        val request = ImageRequest.Builder(context)
            .data(file)
            .size(BACKDROP_EDGE)
            .scale(Scale.FIT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val small = imageLoader.execute(request).image?.toBitmap() ?: return null
        return withContext(Dispatchers.Default) {
            val pixels = IntArray(small.width * small.height)
            small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
            val blurred = BoxBlur.blur(pixels, small.width, small.height, BACKDROP_RADIUS)
            Bitmap.createBitmap(blurred, small.width, small.height, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    }

    private companion object {
        /** Largest ratio between the formats of picture and display at which edges are cut off. */
        const val MAX_CROP = 1.25f
        const val BACKDROP_EDGE = 96
        const val BACKDROP_RADIUS = 5
    }
}

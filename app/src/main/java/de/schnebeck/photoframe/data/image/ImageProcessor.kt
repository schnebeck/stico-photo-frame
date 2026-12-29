// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.image

import android.graphics.Bitmap
import androidx.exifinterface.media.ExifInterface
import de.schnebeck.photoframe.domain.image.ImageAnalyzer
import de.schnebeck.photoframe.domain.image.ImageStats
import java.io.File

data class ProcessedImage(
    val width: Int,
    val height: Int,
    val stats: ImageStats?,
)

/** Stores a picture in the size of the display and measures its brightness and colours. */
class ImageProcessor(maxEdge: () -> Int) {
    private val scaler = ImageScaler(maxEdge = maxEdge)

    /** Returns null if [source] is not an image the device can decode. */
    fun process(source: File, exif: ExifInterface?, target: File): ProcessedImage? {
        return scaler.load(source, exif)?.let { store(it, target) }
    }

    /** The same for a [picture] that is decoded already. */
    fun process(picture: Bitmap, target: File): ProcessedImage = store(scaler.fit(picture), target)

    private fun store(upright: Bitmap, target: File): ProcessedImage {
        try {
            scaler.write(upright, target)
            return ProcessedImage(upright.width, upright.height, analyze(upright))
        } finally {
            upright.recycle()
        }
    }

    private fun analyze(bitmap: Bitmap): ImageStats? {
        val sample = Bitmap.createScaledBitmap(bitmap, SAMPLE_EDGE, SAMPLE_EDGE, true)
        val pixels = IntArray(SAMPLE_EDGE * SAMPLE_EDGE)
        sample.getPixels(pixels, 0, SAMPLE_EDGE, 0, 0, SAMPLE_EDGE, SAMPLE_EDGE)
        if (sample !== bitmap) {
            sample.recycle()
        }
        return ImageAnalyzer.analyze(pixels)
    }

    private companion object {
        const val SAMPLE_EDGE = 64
    }
}

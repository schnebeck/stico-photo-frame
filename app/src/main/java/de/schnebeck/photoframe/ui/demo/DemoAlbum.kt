// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import de.schnebeck.photoframe.domain.image.ImageAnalyzer
import de.schnebeck.photoframe.domain.image.ImageStats
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.domain.model.VideoClip
import de.schnebeck.photoframe.R
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Paints the pictures of the demo into files, so that they take the same way as real photos. */
class DemoAlbum(private val context: Context) {
    private val folder = File(context.cacheDir, "demo")

    suspend fun paint(): Map<DemoPicture, Photo> = withContext(Dispatchers.Default) {
        folder.mkdirs()
        DemoPicture.entries.associateWith { picture ->
            ensureActive()
            paint(picture)
        }
    }

    /** The evening at the sea in motion. It is silent, and so is the demo. */
    suspend fun clip(): VideoClip = withContext(Dispatchers.IO) {
        folder.mkdirs()
        val file = File(folder, "boat.video")
        context.resources.openRawResource(R.raw.demo_boat).use { from -> file.outputStream().use(from::copyTo) }
        VideoClip(file, CLIP_LENGTH, hasSound = true)
    }

    fun delete() {
        folder.deleteRecursively()
    }

    private fun paint(picture: DemoPicture): Photo {
        val (width, height) = if (picture.isPortrait) SHORT_EDGE to LONG_EDGE else LONG_EDGE to SHORT_EDGE
        val file = File(folder, "${picture.name.lowercase()}.jpg")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        picture.paint(SceneryPainter(Canvas(bitmap)))
        val stats = measure(bitmap)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        bitmap.recycle()
        return Photo(
            id = file.path,
            folder = "/",
            file = file,
            caption = picture.caption?.let(context::getString),
            takenAt = picture.takenOn.atStartOfDay(),
            orientation = PhotoOrientation.of(width, height),
            stats = stats,
        )
    }

    private fun measure(bitmap: Bitmap): ImageStats? {
        val small = Bitmap.createScaledBitmap(bitmap, SAMPLE_EDGE, SAMPLE_EDGE, true)
        val pixels = IntArray(SAMPLE_EDGE * SAMPLE_EDGE)
        small.getPixels(pixels, 0, SAMPLE_EDGE, 0, 0, SAMPLE_EDGE, SAMPLE_EDGE)
        small.recycle()
        return ImageAnalyzer.analyze(pixels)
    }

    private companion object {
        const val LONG_EDGE = 1440
        const val SHORT_EDGE = 960
        const val SAMPLE_EDGE = 64
        const val QUALITY = 92
        val CLIP_LENGTH = 8.seconds
    }
}

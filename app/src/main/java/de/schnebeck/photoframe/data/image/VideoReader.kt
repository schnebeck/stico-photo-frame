// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.image

import android.graphics.Bitmap
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.util.Log
import de.schnebeck.photoframe.data.metadata.VideoDate
import java.io.File
import java.io.IOException
import java.time.LocalDateTime

/** What the slideshow has to know about a video. */
class VideoFacts(
    /** The first picture, upright. */
    val still: Bitmap,
    val millis: Long,
    val hasSound: Boolean,
    val takenAt: LocalDateTime?,
)

/** Finds out whether and how the device can play a video. */
class VideoReader {
    /** Returns null for a video the device cannot play. */
    fun read(file: File): VideoFacts? = try {
        val formats = formatsIn(file)
        val picture = formats.firstOrNull { it.isVideo() }
        if (picture != null && isPlayable(picture)) {
            describe(file, formats.any { it.isSound() })
        } else {
            Log.i(TAG, "Not playable: ${picture?.getString(MediaFormat.KEY_MIME)}")
            null
        }
    } catch (e: IOException) {
        logUnplayable(e)
    } catch (e: RuntimeException) {
        // The platform reports damaged files with exceptions of several unchecked types
        logUnplayable(e)
    }

    private fun logUnplayable(cause: Exception): VideoFacts? {
        Log.i(TAG, "Not playable: ${cause.javaClass.simpleName}")
        return null
    }

    private fun formatsIn(file: File): List<MediaFormat> {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.path)
            return (0 until extractor.trackCount).map(extractor::getTrackFormat)
        } finally {
            extractor.release()
        }
    }

    /**
     * Compares only the type and the size. Devices understand more profiles than they declare, and the
     * first picture, which has to be decoded anyway, shows whether they do.
     */
    private fun isPlayable(format: MediaFormat): Boolean {
        val type = format.getString(MediaFormat.KEY_MIME) ?: return false
        val width = format.getInteger(MediaFormat.KEY_WIDTH)
        val height = format.getInteger(MediaFormat.KEY_HEIGHT)
        val wanted = MediaFormat.createVideoFormat(type, maxOf(width, height), minOf(width, height))
        return MediaCodecList(MediaCodecList.REGULAR_CODECS).findDecoderForFormat(wanted) != null
    }

    private fun describe(file: File, hasSound: Boolean): VideoFacts? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.path)
            val millis = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            val still = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (millis == null || millis < SHORTEST_MILLIS || still == null) {
                return null
            }
            val date = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
            return VideoFacts(still, millis, hasSound, VideoDate.local(date))
        } finally {
            retriever.release()
        }
    }

    private fun MediaFormat.isVideo() = getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/")

    private fun MediaFormat.isSound() = getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")

    private companion object {
        const val TAG = "VideoReader"
        const val SHORTEST_MILLIS = 500L
    }
}

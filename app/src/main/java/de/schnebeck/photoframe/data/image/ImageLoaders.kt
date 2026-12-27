// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.image

import android.content.Context
import coil3.ImageLoader
import coil3.memory.MemoryCache

/** Builds the image loader of the slideshow. */
object ImageLoaders {
    /** Share of the app's memory: room for the shown and the next slide on a small device. */
    private const val MEMORY_SHARE = 0.2

    /** The pictures already lie on disk in display size, a second copy there would be waste. */
    fun create(context: Context): ImageLoader = ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, MEMORY_SHARE).build() }
        .diskCache(null)
        .build()
}

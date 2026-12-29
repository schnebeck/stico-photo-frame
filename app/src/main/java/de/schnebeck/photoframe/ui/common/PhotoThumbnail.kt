// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.PhotoFrameApp
import de.schnebeck.photoframe.domain.model.Photo

private const val SYMBOL_SHARE = 0.3f

/** Photo decoded in the small size in which it is shown. A symbol marks the first picture of a video. */
@Composable
fun PhotoThumbnail(photo: Photo, modifier: Modifier = Modifier, description: String? = photo.caption) {
    val app = LocalContext.current.applicationContext as PhotoFrameApp
    Box(modifier, contentAlignment = Alignment.Center) {
        AsyncImage(
            model = photo.file,
            contentDescription = description,
            imageLoader = app.container.imageLoader,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Fit,
        )
        if (photo.video != null) {
            Image(painterResource(CoreR.drawable.ic_video), null, Modifier.fillMaxSize(SYMBOL_SHARE))
        }
    }
}

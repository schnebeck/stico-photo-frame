// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import de.schnebeck.photoframe.PhotoFrameApp
import de.schnebeck.photoframe.domain.model.Photo

/** Photo decoded in the small size in which it is shown. */
@Composable
fun PhotoThumbnail(photo: Photo, modifier: Modifier = Modifier, description: String? = photo.caption) {
    val app = LocalContext.current.applicationContext as PhotoFrameApp
    AsyncImage(
        model = photo.file,
        contentDescription = description,
        imageLoader = app.container.imageLoader,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

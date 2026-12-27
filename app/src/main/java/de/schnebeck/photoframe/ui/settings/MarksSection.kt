// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.ui.common.PhotoThumbnail
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import de.schnebeck.photoframe.ui.settings.rows.InfoRow
import de.schnebeck.photoframe.ui.settings.rows.SettingsColumnSpacing
import de.schnebeck.photoframe.ui.settings.rows.SliderRow

private val ThumbnailWidth = 120.dp
private val ThumbnailHeight = 80.dp

/** Weight of the photos with a heart, and the way back for hidden photos. */
@Composable
fun MarksSection(slideshow: SlideshowSettings, viewModel: SettingsViewModel) {
    val marked by viewModel.markedPhotos.collectAsStateWithLifecycle(initialValue = MarkedPhotos())
    GroupTitle(stringResource(R.string.folder_favorites))
    if (marked.favoriteCount == 0) {
        InfoRow(stringResource(R.string.favorites_none), stringResource(R.string.favorites_hint))
    } else if (slideshow.shuffle) {
        SliderRow(
            title = stringResource(R.string.favorites_weight),
            values = SlideshowSettings.FAVORITE_WEIGHT_CHOICES,
            selected = slideshow.favoriteWeight,
            label = { weight ->
                if (weight == 1) {
                    stringResource(R.string.favorites_like_others)
                } else {
                    stringResource(R.string.favorites_times, weight)
                }
            },
            hint = pluralStringResource(R.plurals.favorites_count, marked.favoriteCount, marked.favoriteCount),
        ) { weight -> viewModel.update { it.copy(slideshow = it.slideshow.copy(favoriteWeight = weight)) } }
    } else {
        InfoRow(stringResource(R.string.favorites_weight), stringResource(R.string.favorites_in_order))
    }
    if (marked.hidden.isNotEmpty()) {
        InfoRow(stringResource(R.string.hidden_title), stringResource(R.string.hidden_hint))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(SettingsColumnSpacing)) {
            items(marked.hidden, key = { it.id }) { photo ->
                PhotoThumbnail(
                    photo = photo,
                    modifier = Modifier
                        .width(ThumbnailWidth)
                        .height(ThumbnailHeight)
                        .clickable { viewModel.onShowAgain(photo) },
                    description = stringResource(R.string.hidden_show_again),
                )
            }
        }
    }
}

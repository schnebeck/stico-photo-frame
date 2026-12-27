// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide

/** Share of the width for the photo itself; the previews stand on both sides of it. */
private const val PHOTO_WEIGHT = 2.1f

/** Share of the height for the photo on a display in portrait format, compared with the previews. */
private const val PHOTO_HEIGHT_WEIGHT = 2.2f

class PhotosContent(
    val shown: LoadedSlide,
    val previous: Slide?,
    val next: Slide?,
    val isPlaying: Boolean,
)

/**
 * The photo on display with the one before and the one after it. Touching these goes on step by step;
 * the buttons below act on the photo in the middle.
 */
@Composable
fun PhotosPage(content: PhotosContent, colors: PageColors, actions: FrameActions, startsAsking: Boolean = false) {
    val photos = content.shown.slide.photos
    var isAsking by remember(content.shown.slide.id) { mutableStateOf(startsAsking) }
    var chosen by remember(content.shown.slide.id) { mutableIntStateOf(0) }
    val photo = photos[chosen.coerceIn(photos.indices)]
    val taps = remember { SteadyTaps() }
    val ask = { value: Boolean -> taps.once { isAsking = value } }
    val lastButton = @Composable { style: PageStyle, modifier: Modifier ->
        val label = if (isAsking) R.string.photo_hide_no else R.string.photo_hide
        val icon = if (isAsking) null else CoreR.drawable.ic_hide
        BigButton(stringResource(label), style, ask(!isAsking), modifier, icon)
    }
    PageLayout(
        colors = colors,
        onClose = actions::close,
        buttons = { style ->
            if (!style.isWide) {
                lastButton(style, Modifier.weight(1f))
            }
            val open = { actions.open(FramePage.Overview) }
            val text = stringResource(CoreR.string.page_overview)
            BigButton(text, style, open, Modifier.weight(1f), CoreR.drawable.ic_calendar)
        },
    ) { style ->
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap)) {
            PhotoWithNeighbours(content, style, actions) { modifier ->
                LargePhoto(content.shown, chosen, isAsking, style, onChoose = { chosen = it }, modifier)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
                val modifier = Modifier.weight(1f)
                if (isAsking) {
                    val hide = taps.once { actions.hide(photo) }
                    BigButton(stringResource(R.string.photo_hide_yes), style, hide, modifier)
                    Spacer(modifier)
                } else {
                    FavoriteButton(photo, style, taps, actions, modifier)
                    val playText = if (content.isPlaying) R.string.action_pause else R.string.action_play
                    val playIcon = if (content.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                    val toggle = taps.once(actions::togglePlaying)
                    BigButton(stringResource(playText), style, toggle, modifier, playIcon)
                }
                if (style.isWide) {
                    lastButton(style, modifier)
                }
            }
        }
    }
}

@Composable
private fun FavoriteButton(
    photo: Photo,
    style: PageStyle,
    taps: SteadyTaps,
    actions: FrameActions,
    modifier: Modifier,
) = BigButton(
    text = stringResource(R.string.photo_favorite),
    style = style,
    onClick = taps.once { actions.setFavorite(photo, !photo.isFavorite) },
    modifier = modifier,
    icon = if (photo.isFavorite) CoreR.drawable.ic_heart else CoreR.drawable.ic_heart_outline,
    look = if (photo.isFavorite) ButtonLook.SELECTED else ButtonLook.PLAIN,
)

@Composable
private fun ColumnScope.PhotoWithNeighbours(
    content: PhotosContent,
    style: PageStyle,
    actions: FrameActions,
    photo: @Composable (Modifier) -> Unit,
) {
    val previous = @Composable { modifier: Modifier ->
        PreviewButton(content.previous, R.string.action_previous, isForward = false, style, actions, modifier)
    }
    val next = @Composable { modifier: Modifier ->
        PreviewButton(content.next, R.string.action_next, isForward = true, style, actions, modifier)
    }
    if (style.isWide) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
            previous(Modifier.weight(1f).fillMaxHeight())
            photo(Modifier.weight(PHOTO_WEIGHT).fillMaxHeight())
            next(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        photo(Modifier.fillMaxWidth().weight(PHOTO_HEIGHT_WEIGHT))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
            previous(Modifier.weight(1f).fillMaxHeight())
            next(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

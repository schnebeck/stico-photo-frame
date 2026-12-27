// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoDateMode
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.common.PhotoThumbnail
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.overlay.captionOf
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide
import de.schnebeck.photoframe.ui.theme.FrameColors

private const val CHANGE_MILLIS = 250

/** Photo or pair in the middle, below it what it shows, or the question before it is hidden. */
@Composable
fun LargePhoto(
    shown: LoadedSlide,
    chosen: Int,
    isAsking: Boolean,
    style: PageStyle,
    onChoose: (Int) -> Unit,
    modifier: Modifier,
) {
    val photo = shown.slide.photos[chosen.coerceIn(shown.slide.photos.indices)]
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(style.gap / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = shown,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = { fadeIn(tween(CHANGE_MILLIS)) togetherWith fadeOut(tween(CHANGE_MILLIS)) },
            contentAlignment = Alignment.Center,
            contentKey = { it.slide.id },
            label = "photo",
        ) { slide -> Pictures(slide, chosen, style, onChoose) }
        val text = when {
            isAsking -> stringResource(R.string.photo_hide_question)
            shown.slide.photos.size > 1 -> stringResource(R.string.photo_pair_hint)
            else -> photoText(photo)
        }
        ButtonText(text, style.tileHint.copy(textAlign = TextAlign.Center))
    }
}

/** Of a pair, the photo the buttons act on has a frame; the other one can be chosen. */
@Composable
private fun Pictures(slide: LoadedSlide, chosen: Int, style: PageStyle, onChoose: (Int) -> Unit) {
    val isPair = slide.pictures.size > 1
    Row(
        Modifier.fillMaxHeight(),
        horizontalArrangement = Arrangement.spacedBy(style.gap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        slide.pictures.forEachIndexed { index, picture ->
            val frame = if (isPair && index == chosen) {
                Modifier.border(style.chosenBorder, FrameColors.Brass)
            } else {
                Modifier
            }
            val choice = if (isPair) Modifier.clickable { onChoose(index) } else Modifier
            Image(
                bitmap = picture.image,
                contentDescription = picture.photo.caption,
                modifier = Modifier
                    .weight(picture.ratio, fill = false)
                    .aspectRatio(picture.ratio)
                    .then(choice)
                    .then(frame),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun photoText(photo: Photo): String {
    val separator = stringResource(R.string.overlay_caption_separator)
    return captionOf(photo, PhotoDateMode.ALWAYS, rememberClockFormats(), separator).orEmpty()
}

/** Goes to the photo it shows. The whole area can be touched. */
@Composable
fun PreviewButton(
    slide: Slide?,
    label: Int,
    isForward: Boolean,
    style: PageStyle,
    actions: FrameActions,
    modifier: Modifier,
) {
    if (slide == null) {
        Spacer(modifier)
        return
    }
    val go = if (isForward) actions::nextPhoto else actions::previousPhoto
    Column(
        modifier.tile(style, go).padding(style.gap / 2),
        verticalArrangement = Arrangement.spacedBy(style.gap / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(style.gap / 2)) {
            slide.photos.forEach { PhotoThumbnail(it, Modifier.weight(1f).fillMaxHeight()) }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(style.gap / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isForward) {
                Arrow(R.drawable.ic_previous, style)
            }
            ButtonLabel(label, style)
            if (isForward) {
                Arrow(R.drawable.ic_next, style)
            }
        }
    }
}

@Composable
private fun RowScope.ButtonLabel(label: Int, style: PageStyle) {
    Column(Modifier.weight(1f, fill = false)) {
        ButtonText(stringResource(label), style.button.copy(textAlign = TextAlign.Center))
    }
}

@Composable
private fun Arrow(icon: Int, style: PageStyle) {
    Icon(painterResource(icon), null, Modifier.size(style.icon), style.colors.text)
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.ui.pages.ButtonLook
import de.schnebeck.photoframe.ui.pages.ButtonText
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.PageStyle
import de.schnebeck.photoframe.ui.pages.StackButton
import de.schnebeck.photoframe.ui.pages.SteadyTaps

/** Shares of the width for the way through the photos; the names of the outer buttons are the longer ones. */
private const val WAY_SHARE = 1.1f
private const val PLAY_SHARE = 0.8f

/** What a hand has decided about the slide on display so far. */
@Stable
class PhotoChoice(startsAsking: Boolean) {
    /** Photo of a pair the buttons act on. */
    var index by mutableIntStateOf(0)

    /** Whether the question is open that comes before a photo is hidden. */
    var isAsking by mutableStateOf(startsAsking)
}

/**
 * Buttons for the photo: the heart on the left, the way through the photos in the middle below the
 * photo, and on the right the one that hides it. A page in the place of the photo has neither a heart
 * nor can it be hidden; the places stay free, so that no other button moves below the finger.
 */
@Composable
fun PhotoBar(content: ControlsContent, choice: PhotoChoice, plan: ControlsPlan, actions: FrameActions) {
    val style = plan.style
    val taps = remember { SteadyTaps() }
    val photo = content.photoAt(choice.index)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = style.padding),
        horizontalArrangement = Arrangement.spacedBy(style.gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val side = if (style.isWide) Modifier.width(plan.sideWidth) else Modifier.weight(1f)
        when {
            photo == null -> Spacer(side)
            choice.isAsking -> HideButton(R.string.photo_hide_yes, style, taps.once { actions.hide(photo) }, side)
            else -> HeartButton(photo, style, taps.once { actions.setFavorite(photo, !photo.isFavorite) }, side)
        }
        Box(Modifier.weight(1f).height(style.buttonHeight), contentAlignment = Alignment.Center) {
            when {
                !choice.isAsking -> WayButtons(content, style, taps, actions)
                style.isWide -> HideQuestion(style)
            }
        }
        val label = if (choice.isAsking) R.string.photo_hide_no else R.string.photo_hide
        if (photo == null) {
            Spacer(side)
        } else {
            val ask = taps.once { choice.isAsking = !choice.isAsking }
            HideButton(label, style, ask, side, hasSymbol = !choice.isAsking)
        }
    }
}

@Composable
fun HideQuestion(style: PageStyle) =
    ButtonText(stringResource(R.string.photo_hide_question), style.tileHint.copy(textAlign = TextAlign.Center))

/** On a display in portrait format the neighbours themselves are the buttons that lead to them. */
@Composable
private fun WayButtons(content: ControlsContent, style: PageStyle, taps: SteadyTaps, actions: FrameActions) {
    val playText = if (content.isPlaying) R.string.action_pause else R.string.action_play
    val playIcon = if (content.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
        val part = Modifier.weight(WAY_SHARE)
        if (style.isWide) {
            WayButton(R.string.action_previous, R.drawable.ic_previous, content.previous != null, style, part) {
                actions.browse(isForward = false)
            }
        }
        val toggle = taps.once(actions::togglePlaying)
        StackButton(stringResource(playText), playIcon, style, toggle, Modifier.weight(PLAY_SHARE))
        if (style.isWide) {
            WayButton(R.string.action_next, R.drawable.ic_next, content.next != null, style, part) {
                actions.browse(isForward = true)
            }
        }
    }
}

@Composable
private fun WayButton(text: Int, icon: Int, isUsable: Boolean, style: PageStyle, modifier: Modifier, go: () -> Unit) {
    if (isUsable) {
        StackButton(stringResource(text), icon, style, go, modifier)
    } else {
        Spacer(modifier)
    }
}

@Composable
private fun HeartButton(photo: Photo, style: PageStyle, onClick: () -> Unit, modifier: Modifier) = StackButton(
    text = stringResource(R.string.photo_favorite),
    icon = if (photo.isFavorite) CoreR.drawable.ic_heart else CoreR.drawable.ic_heart_outline,
    style = style,
    onClick = onClick,
    modifier = modifier,
    look = if (photo.isFavorite) ButtonLook.SELECTED else ButtonLook.PLAIN,
)

@Composable
private fun HideButton(
    text: Int,
    style: PageStyle,
    onClick: () -> Unit,
    modifier: Modifier,
    hasSymbol: Boolean = false,
) = StackButton(stringResource(text), CoreR.drawable.ic_hide.takeIf { hasSymbol }, style, onClick, modifier)

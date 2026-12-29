// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.video

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.model.OverlayPosition
import de.schnebeck.photoframe.domain.model.OverlaySettings

/** Large enough for unsteady hands, while the symbol itself stays small. */
private val TouchSize = 96.dp
private val DiscMargin = 18.dp
private val SymbolMargin = 13.dp
private val DiscColor = Color(0x80000000)

/** The sound of the videos and how to switch it. */
@Immutable
class SoundSwitch(
    /** Slide whose video can be heard. */
    val loudSlide: String? = null,
    val onSwitch: (slideId: String, isOn: Boolean) -> Unit = { _, _ -> },
    val onEnded: (slideId: String) -> Unit = {},
)

val LocalSoundSwitch = staticCompositionLocalOf { SoundSwitch() }

/**
 * What the video of a slide does while the slide comes, stays and goes. Null before it has arrived, so that
 * the transition does not have to share the device with the start of a player.
 */
@Composable
fun AnimatedVisibilityScope.rememberPlayback(slideId: String, isMoving: Boolean): Playback? {
    var hasArrived by remember { mutableStateOf(false) }
    var wasLoud by remember { mutableStateOf(false) }
    val isLoud = LocalSoundSwitch.current.loudSlide == slideId
    if (transition.currentState == EnterExitState.Visible) {
        hasArrived = true
    }
    if (isLoud) {
        wasLoud = true
    }
    // A video that has been heard to its end does not begin again on its way out
    val isOver = wasLoud && transition.targetState == EnterExitState.PostExit
    return when {
        !hasArrived -> null
        isLoud -> Playback.LOUD
        isOver || !isMoving -> Playback.STILL
        else -> Playback.QUIET
    }
}

/** Says that there is something to hear, and lets a tap decide about it. */
@Composable
fun SoundMark(isLoud: Boolean, onSwitch: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(if (isLoud) R.string.video_sound_off else R.string.video_sound_on)
    val icon = if (isLoud) CoreR.drawable.ic_sound else CoreR.drawable.ic_sound_off
    Box(
        modifier.size(TouchSize).clip(CircleShape).clickable(role = Role.Button) { onSwitch(!isLoud) },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.padding(DiscMargin).size(TouchSize).background(DiscColor, CircleShape).padding(SymbolMargin)) {
            Icon(painterResource(icon), label, Modifier.size(TouchSize), Color.White)
        }
    }
}

/** Place on the right side that no other information needs; without a free one, the lower corner. */
fun soundCorner(overlays: OverlaySettings): Alignment {
    val taken = OverlayKind.entries.map(overlays::placement).filter { it.enabled }.map { it.position }.toSet()
    val free = listOf(OverlayPosition.BOTTOM_END, OverlayPosition.CENTER_END, OverlayPosition.TOP_END) - taken
    return when (free.firstOrNull()) {
        OverlayPosition.CENTER_END -> Alignment.CenterEnd
        OverlayPosition.TOP_END -> Alignment.TopEnd
        else -> Alignment.BottomEnd
    }
}

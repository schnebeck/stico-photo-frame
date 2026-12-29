// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.video

import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import de.schnebeck.photoframe.domain.model.VideoClip
import de.schnebeck.photoframe.system.SoundFocus

/** The moving picture of [clip]. Before its first frame arrives, the view is transparent. */
@Composable
fun VideoView(clip: VideoClip, playback: Playback, onEnded: () -> Unit, onSilenced: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current.applicationContext
    val end by rememberUpdatedState(onEnded)
    val silence by rememberUpdatedState(onSilenced)
    val player = remember(clip) { VideoPlayer(clip.file, SoundFocus(context) { silence() }) { end() } }
    DisposableEffect(player) { onDispose(player::release) }
    LifecycleStartEffect(player) {
        player.isInFront = true
        onStopOrDispose {
            player.isInFront = false
            silence()
        }
    }
    SideEffect { player.playback = playback }
    AndroidView(
        factory = { viewContext ->
            TextureView(viewContext).apply {
                isOpaque = false
                surfaceTextureListener = player
            }
        },
        modifier = modifier,
    )
}

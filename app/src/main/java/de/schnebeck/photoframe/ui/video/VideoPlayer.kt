// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.video

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.util.Log
import android.view.Surface
import android.view.TextureView
import de.schnebeck.photoframe.system.SoundFocus
import java.io.File
import java.io.IOException

enum class Playback {
    /** The picture stands still. */
    STILL,

    /** Without sound, from the beginning again after the end. */
    QUIET,

    /** With sound, from the beginning to the end. */
    LOUD,
}

/** Plays one video file on a [TextureView]. Whoever creates it has to call [release]. */
class VideoPlayer(private val file: File, private val focus: SoundFocus, private val onEnded: () -> Unit) :
    TextureView.SurfaceTextureListener {
    private var player: MediaPlayer? = null
    private var isReady = false
    private var isHeard = false

    var playback: Playback = Playback.STILL
        set(value) {
            if (field != value) {
                field = value
                follow()
            }
        }

    /** Nothing plays while another app covers this one. */
    var isInFront: Boolean = false
        set(value) {
            field = value
            follow()
        }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) = open(Surface(surface))

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        release()
        return true
    }

    private fun open(surface: Surface) {
        release()
        val opened = MediaPlayer()
        player = opened
        opened.setOnPreparedListener {
            isReady = true
            follow()
        }
        opened.setOnCompletionListener { if (playback == Playback.LOUD) onEnded() }
        opened.setOnErrorListener { _, what, extra ->
            Log.w(TAG, "The video stops with error $what/$extra")
            release()
            onEnded()
            true
        }
        try {
            opened.setDataSource(file.path)
            opened.setAudioAttributes(SoundFocus.attributes)
            opened.setSurface(surface)
            opened.setVolume(0f, 0f)
            opened.prepareAsync()
        } catch (e: IOException) {
            Log.w(TAG, "The video cannot be opened: ${e.javaClass.simpleName}")
            release()
        }
        // The player holds the surface itself
        surface.release()
    }

    /** Brings the player to what is wanted now. */
    private fun follow() {
        val current = player?.takeIf { isReady } ?: return
        val wanted = if (isInFront) playback else Playback.STILL
        val wantsSound = wanted == Playback.LOUD
        if (wantsSound && !isHeard) {
            focus.take()
            current.seekTo(0)
        } else if (!wantsSound && isHeard) {
            focus.giveBack()
        }
        isHeard = wantsSound
        val volume = if (wantsSound) 1f else 0f
        current.setVolume(volume, volume)
        current.isLooping = !wantsSound
        if (wanted != Playback.STILL) {
            current.start()
        } else if (current.isPlaying) {
            current.pause()
        }
    }

    fun release() {
        if (isHeard) {
            focus.giveBack()
        }
        isHeard = false
        isReady = false
        player?.release()
        player = null
    }

    private companion object {
        const val TAG = "VideoPlayer"
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.util.Log

/**
 * Asks the other apps for silence while a video can be heard, and gives them the word again afterwards.
 * Calls [onLost] if one of them needs it.
 */
class SoundFocus(context: Context, private val onLost: () -> Unit) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            onLost()
        }
    }
    private var request: AudioFocusRequest? = null

    fun take() {
        makeAudible()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val wanted = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(listener)
                .build()
            audio.requestAudioFocus(wanted)
            request = wanted
        } else {
            @Suppress("DEPRECATION")
            audio.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
    }

    fun giveBack() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            request?.let(audio::abandonAudioFocusRequest)
            request = null
        } else {
            @Suppress("DEPRECATION")
            audio.abandonAudioFocus(listener)
        }
    }

    /** Somebody who asks for the sound of a tablet that has been turned down completely wants to hear it. */
    private fun makeAudible() {
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) > 0) {
            return
        }
        val volume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) / QUIET_PART
        try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume.coerceAtLeast(1), 0)
        } catch (_: SecurityException) {
            Log.i(TAG, "The device keeps its silence")
        }
    }

    companion object {
        private const val TAG = "SoundFocus"
        private const val QUIET_PART = 3

        val attributes: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build()
    }
}

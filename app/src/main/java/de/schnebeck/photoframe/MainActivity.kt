// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import de.schnebeck.photoframe.system.WindowController
import de.schnebeck.photoframe.ui.PhotoFrameRoot
import de.schnebeck.photoframe.ui.theme.PhotoFrameTheme
import kotlinx.coroutines.launch

/** The only window of the app: full screen and above the lock screen. */
class MainActivity : ComponentActivity() {
    private lateinit var windowController: WindowController
    private val container: AppContainer
        get() = (application as PhotoFrameApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The keys of the device change the volume of videos, even while none is loud
        volumeControlStream = AudioManager.STREAM_MUSIC
        WindowCompat.setDecorFitsSystemWindows(window, false)
        windowController = WindowController(this)
        windowController.setAlwaysOn(true)
        windowController.showAboveLockScreen()
        setContent {
            PhotoFrameTheme {
                PhotoFrameRoot(windowController)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.frontKeeper.onVisible()
        container.remoteDisplay.onVisibleChanged(true)
        container.link.onVisibleChanged(true)
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            if (container.settings.currentSettings().keepInFront) {
                container.deviceLock.lock(this@MainActivity)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        container.frontKeeper.onHidden()
        container.remoteDisplay.onVisibleChanged(false)
        container.link.onVisibleChanged(false)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            windowController.hideSystemBars()
        }
    }
}

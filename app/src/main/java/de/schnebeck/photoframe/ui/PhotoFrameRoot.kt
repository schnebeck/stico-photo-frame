// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.data.config.CredentialState
import de.schnebeck.photoframe.data.config.CredentialStore
import de.schnebeck.photoframe.data.link.ClientStore
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.system.WindowController
import de.schnebeck.photoframe.ui.common.LocalClientFolders
import de.schnebeck.photoframe.ui.common.containerFactory
import de.schnebeck.photoframe.ui.demo.DemoOccasion
import de.schnebeck.photoframe.ui.demo.DemoScreen
import de.schnebeck.photoframe.ui.onboarding.OnboardingScreen
import de.schnebeck.photoframe.ui.settings.SettingsScreen
import de.schnebeck.photoframe.ui.slideshow.SlideshowScreen
import de.schnebeck.photoframe.ui.standby.StandbyOverlay
import de.schnebeck.photoframe.ui.standby.StandbyViewModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Interval at which the full-screen mode is renewed in case the system has ended it. */
private val FullScreenRenewal = 15.seconds

/** Pages of a frame that is set up. */
private enum class Page {
    SLIDESHOW,
    SETTINGS,
    SETUP,
}

/** Loads the stored account and keeps the background work planned. */
class RootViewModel(
    credentials: CredentialStore,
    private val settings: SettingsRepository,
    private val scheduler: WorkScheduler,
    clients: ClientStore,
) : ViewModel() {
    val credentialState = credentials.state
    val clientFolders = clients.config.map { it.photoFolders }

    init {
        viewModelScope.launch {
            if (credentials.current() != null) {
                scheduler.schedule(settings.currentSettings().syncIntervalMinutes)
            }
        }
    }
}

@Composable
fun PhotoFrameRoot(windowController: WindowController) {
    val viewModel = viewModel<RootViewModel>(
        factory = containerFactory { RootViewModel(it.credentials, it.settings, it.scheduler, it.clients) },
    )
    val credentialState by viewModel.credentialState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        while (true) {
            windowController.hideSystemBars()
            delay(FullScreenRenewal)
        }
    }
    // The window also covers the area around a camera in the display; the content keeps clear of it
    Box(Modifier.fillMaxSize().background(Color.Black).displayCutoutPadding()) {
        when (credentialState) {
            CredentialState.Loading -> Unit
            CredentialState.Missing -> FirstStart()
            is CredentialState.Present -> {
                val folders by viewModel.clientFolders.collectAsStateWithLifecycle(initialValue = emptyMap())
                CompositionLocalProvider(LocalClientFolders provides folders) { FramePages(windowController) }
            }
        }
    }
}

/** Without an account there is only the setup, and the demo with the default settings. */
@Composable
private fun FirstStart() {
    var isDemo by rememberSaveable { mutableStateOf(false) }
    if (isDemo) {
        DemoScreen(DemoOccasion.SHOWCASE, FrameSettings(), onClose = { isDemo = false })
    } else {
        OnboardingScreen(onDemo = { isDemo = true })
    }
}

/** Standby covers the slideshow only; settings and setup stay visible while they are in use. */
@Composable
private fun FramePages(windowController: WindowController) {
    val standbyViewModel = viewModel<StandbyViewModel>(
        factory = containerFactory { StandbyViewModel(it.settings, it.lightSensor, it.night, it.remoteDisplay) },
    )
    val standby by standbyViewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(Page.SLIDESHOW) }
    val isDark = standby.isStandby && page == Page.SLIDESHOW
    val restEnd = standby.restEnd?.takeIf { isDark }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { standbyViewModel.onStart() }
    LaunchedEffect(isDark) {
        windowController.setStandby(isDark)
        standbyViewModel.onDarkChanged(isDark)
    }
    LaunchedEffect(restEnd) { standbyViewModel.rest(restEnd) { windowController.setAlwaysOn(!it) } }
    val closePage = {
        standbyViewModel.onWake()
        page = Page.SLIDESHOW
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (page) {
            Page.SLIDESHOW -> {
                SlideshowScreen(isAwake = !isDark, onOpenSettings = { page = Page.SETTINGS })
                StandbyOverlay(standby, standbyViewModel::onWake)
            }
            Page.SETTINGS -> SettingsScreen(onClose = closePage, onSetup = { page = Page.SETUP })
            Page.SETUP -> OnboardingScreen(onClose = closePage)
        }
    }
}

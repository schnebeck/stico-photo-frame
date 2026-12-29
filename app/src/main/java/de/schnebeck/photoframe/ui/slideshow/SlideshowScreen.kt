// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.ui.calendar.place
import de.schnebeck.photoframe.ui.common.containerFactory
import de.schnebeck.photoframe.ui.common.FrameTouch
import de.schnebeck.photoframe.ui.common.LocalFrameTouch
import de.schnebeck.photoframe.ui.common.swipes
import de.schnebeck.photoframe.ui.controls.rememberPhotoTurn
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.OpenPage
import de.schnebeck.photoframe.ui.pages.rememberPageView
import de.schnebeck.photoframe.ui.video.LocalSoundSwitch
import de.schnebeck.photoframe.ui.video.SoundSwitch
import java.time.LocalDate

/**
 * Full-screen slideshow. A tap on some information opens the page about it, one on the photo the controls.
 * A swipe turns the photos in their full size.
 */
@Composable
fun SlideshowScreen(isAwake: Boolean, onOpenSettings: () -> Unit) {
    val viewModel = viewModel<SlideshowViewModel>(
        factory = containerFactory {
            SlideshowViewModel(
                it.photos, it.settings, it.sync, it.slideLoader, it.info, it.marks, it.clients, it.remoteDisplay,
                it.notes,
            )
        },
    )
    val pages = viewModel.pages
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val open by pages.page.collectAsStateWithLifecycle()
    LaunchedEffect(isAwake) { viewModel.onAwakeChanged(isAwake) }
    DisposableEffect(viewModel) {
        viewModel.onOpenChanged(true)
        onDispose {
            viewModel.onOpenChanged(false)
            viewModel.onAwakeChanged(false)
        }
    }
    // The back key closes a page; it leaves the frame only if that is allowed. Notes wait for their tap
    BackHandler(enabled = open != null || settings?.keepInFront != false) {
        if (open?.page != FramePage.Notes) {
            pages.close()
        }
    }
    val touch = remember(pages) { PageTouch(pages) }
    CompositionLocalProvider(LocalFrameTouch provides touch) {
        FixedLetters {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .onSizeChanged { viewModel.onViewportChanged(it.width, it.height) }
                    .pointerInput(viewModel) {
                        detectTapGestures {
                            val hasPhoto = viewModel.shown.value != null
                            pages.open(if (hasPhoto) FramePage.Photos else FramePage.Overview)
                        }
                    },
            ) {
                val view = rememberPageView(open)
                val lift = animateFloatAsState(
                    targetValue = if (view.hasControls) 1f else 0f,
                    animationSpec = tween(OpenPage.LIFT_MILLIS),
                    label = "lift",
                )
                val row by viewModel.row.collectAsStateWithLifecycle()
                val turn = rememberPhotoTurn(row, view.hasControls) { lift.value }
                settings?.let { current ->
                    // A screen reader only reads what is visible, not the frame below an open page
                    val semantics = if (open == null) Modifier else Modifier.clearAndSetSemantics { }
                    val turned = semantics.swipes { viewModel.leafing.onSwipe(it, hasControls = false) }
                    val isTurning = turn != null
                    val isInSight = isAwake && open == null
                    Photo(viewModel, row.slide, current, isInSight, { lift.value }, isTurning, turned)
                    SlideshowPages(view, lift, row, turn, viewModel, current, isAwake, onOpenSettings)
                }
            }
        }
    }
}

private class PageTouch(private val pages: PageDirector) : FrameTouch {
    override fun showOverview() = pages.open(FramePage.Overview)

    override fun showWeather() = pages.open(FramePage.Weather)

    override fun showDay(date: LocalDate) = pages.open(FramePage.Day(date))
}

@Composable
private fun Photo(
    viewModel: SlideshowViewModel,
    slide: LoadedSlide?,
    settings: FrameSettings,
    isInSight: Boolean,
    lift: () -> Float,
    isTurning: Boolean,
    modifier: Modifier,
) {
    val place by viewModel.place.collectAsStateWithLifecycle()
    val activeFolder by viewModel.activeFolder.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val loudSlide by viewModel.loudSlide.collectAsStateWithLifecycle()
    val sound = remember(viewModel, loudSlide) {
        SoundSwitch(loudSlide, viewModel::onSoundSwitched, viewModel::onVideoEnded)
    }
    CompositionLocalProvider(LocalSoundSwitch provides sound) {
        FrameView(slide, place, settings, timer, isPlaying && isInSight, modifier, lift, isTurning) { area ->
            EmptyFrame(syncStatus, activeFolder, area)
        }
    }
}

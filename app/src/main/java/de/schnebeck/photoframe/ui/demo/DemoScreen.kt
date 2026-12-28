// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.PhotoFrameApp
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.ui.common.LocalSampleInfo
import de.schnebeck.photoframe.ui.pages.OpenPage
import de.schnebeck.photoframe.ui.slideshow.FixedLetters
import de.schnebeck.photoframe.ui.slideshow.FrameView
import de.schnebeck.photoframe.ui.slideshow.SlideTimer
import java.time.LocalDateTime

private const val LOOK_FADE_MILLIS = 400
private const val COVER_FADE_MILLIS = 300

/**
 * Shows all functions and settings one after the other, with painted pictures and invented birthdays.
 * The frame above the bar is the real one in a smaller size; the settings [base] stay as they are.
 */
@Composable
fun DemoScreen(occasion: DemoOccasion, base: FrameSettings, onClose: () -> Unit) {
    val context = LocalContext.current
    val sample = remember { DemoInfo.of(context, LocalDateTime.now()) }
    val player = remember {
        val loader = (context.applicationContext as PhotoFrameApp).container.slideLoader
        DemoPlayer(occasion, base, sample.info.quotes.firstOrNull(), loader, DemoAlbum(context))
    }
    val moment by player.moment.collectAsStateWithLifecycle()
    val timer by player.timer.collectAsStateWithLifecycle()
    val isPlaying by player.isPlaying.collectAsStateWithLifecycle()
    LaunchedEffect(player) { player.run() }
    LifecycleStartEffect(player) {
        player.onVisibleChanged(true)
        onStopOrDispose { player.onVisibleChanged(false) }
    }
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
                .onSizeChanged { player.onViewportChanged(it.width, it.height) }
                .pointerInput(Unit) { ignoreTouches() }
                .clearAndSetSemantics { },
        ) {
            val current = moment
            if (current == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                CompositionLocalProvider(LocalSampleInfo provides sample) {
                    FixedLetters { DemoFrame(current, timer, isPlaying, player) }
                }
            }
        }
        DemoBar(occasion, moment, isPlaying, player, onClose)
    }
}

@Composable
private fun DemoFrame(moment: DemoMoment, timer: SlideTimer?, isPlaying: Boolean, player: DemoPlayer) {
    val lift = animateFloatAsState(
        targetValue = if (moment.beat.cover?.hasControls == true) 1f else 0f,
        animationSpec = tween(OpenPage.LIFT_MILLIS),
        label = "lift",
    )
    AnimatedContent(
        targetState = moment,
        transitionSpec = { fadeIn(tween(LOOK_FADE_MILLIS)) togetherWith fadeOut(snap(LOOK_FADE_MILLIS)) },
        contentKey = { it.beat.settings.appearance to it.beat.settings.overlays },
        label = "look",
    ) { shown ->
        val beat = shown.beat
        val slideshow = beat.settings.slideshow.copy(displaySeconds = beat.seconds.toInt())
        val settings = beat.settings.copy(slideshow = slideshow)
        FrameView(shown.slide, shown.place, settings, timer, isPlaying && beat.isRunning, lift = { lift.value })
    }
    AnimatedContent(
        targetState = moment.takeIf { it.beat.cover != null },
        transitionSpec = { fadeIn(tween(COVER_FADE_MILLIS)) togetherWith fadeOut(tween(COVER_FADE_MILLIS)) },
        contentKey = { it?.coverKey },
        label = "cover",
    ) { shown ->
        Box(Modifier.fillMaxSize()) {
            if (shown != null) {
                DemoCoverPage(shown, { lift.value }, player)
            }
        }
    }
    DemoControls(moment, isPlaying, lift)
}

/** The overview stays where it is while its controls come. */
private val DemoMoment.coverKey: Any
    get() = if (beat.cover is DemoCover.Overview) DemoCover.Overview::class else index

/** The frame of the demo only shows; it is controlled by the bar below it. */
private suspend fun PointerInputScope.ignoreTouches() = awaitPointerEventScope {
    while (true) {
        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

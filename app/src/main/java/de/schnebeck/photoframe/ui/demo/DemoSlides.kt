// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import de.schnebeck.photoframe.domain.model.VideoMode
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.model.FrameLayout
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.model.PhotoDateMode
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.TransitionStyle

private const val MILLIS_PER_SECOND = 1_000f
private const val SECONDS_PER_MINUTE = 60

/** Transition during the quick change of pictures that shows their order. */
private const val QUICK_TRANSITION_MILLIS = 500

/** Steps for the changes of the pictures. */
class DemoSlides(private val base: FrameSettings, private val isLandscape: Boolean) {
    private val current = base.slideshow

    fun steps(): List<DemoStep> = listOfNotNull(
        transitions(),
        transitionTimes(),
        displayTime(),
        videos(),
        zoom(),
        pairs().takeIf { isLandscape },
        order(),
    )

    private fun transitions(): DemoStep {
        val names = mapOf(
            TransitionStyle.CROSSFADE to CoreR.string.transition_crossfade,
            TransitionStyle.DIP_TO_BLACK to CoreR.string.transition_dip_to_black,
            TransitionStyle.SUBTLE_SLIDE to CoreR.string.transition_subtle_slide,
        )
        val pictures = listOf(DemoPicture.MOUNTAINS, DemoPicture.MEADOW, DemoPicture.VILLAGE)
        return DemoStep(
            CoreR.string.slideshow_transition,
            names.entries.zip(pictures).map { (choice, picture) ->
                val settings = base.slides { copy(transition = choice.key) }
                val isChosen = current.transition == choice.key
                DemoBeat(DemoText(choice.value), null, settings, listOf(picture), isChosen = isChosen)
            },
        )
    }

    private fun transitionTimes(): DemoStep {
        val times = listOf(SlideshowSettings.MIN_TRANSITION_MILLIS, SlideshowSettings.MAX_TRANSITION_MILLIS)
        return DemoStep(
            CoreR.string.slideshow_transition_time,
            times.zip(listOf(DemoPicture.SEA, DemoPicture.MOUNTAINS)).map { (millis, picture) ->
                DemoBeat(
                    value = DemoText(CoreR.string.duration_seconds_decimal, millis / MILLIS_PER_SECOND),
                    note = null,
                    settings = base.slides { copy(transitionMillis = millis) },
                    pictures = listOf(picture),
                    isChosen = current.transitionMillis == millis,
                )
            },
        )
    }

    private fun displayTime(): DemoStep {
        val seconds = current.displaySeconds
        val value = if (seconds >= SECONDS_PER_MINUTE && seconds % SECONDS_PER_MINUTE == 0) {
            DemoText(CoreR.string.duration_minutes, seconds / SECONDS_PER_MINUTE)
        } else {
            DemoText(CoreR.string.duration_seconds, seconds)
        }
        val note = DemoText(R.string.demo_display_time_hint)
        val beat = DemoBeat(value, note, base, listOf(DemoPicture.MEADOW), isChosen = true)
        return DemoStep(CoreR.string.slideshow_display_time, beat)
    }

    /** Silent like on the frame, with the symbol that would turn on the sound. */
    private fun videos(): DemoStep {
        val value = if (current.videos == VideoMode.WHOLE) {
            DemoText(CoreR.string.videos_whole)
        } else {
            DemoText(CoreR.string.videos_beginning, SlideshowSettings.VIDEO_BEGINNING_SECONDS)
        }
        val beat = DemoBeat(
            value = value,
            note = DemoText(CoreR.string.slideshow_videos_hint),
            settings = base,
            pictures = listOf(DemoPicture.SEA),
            isChosen = current.videos != VideoMode.OFF,
            seconds = DemoBeat.LONG,
            isVideo = true,
        )
        return DemoStep(CoreR.string.slideshow_videos, beat)
    }

    private fun zoom() = DemoStep(
        CoreR.string.slideshow_ken_burns,
        listOf(true to DemoPicture.VILLAGE, false to DemoPicture.SEA).map { (isOn, picture) ->
            DemoBeat(
                value = switchText(isOn),
                note = DemoText(R.string.demo_zoom_hint),
                settings = base.slides { copy(kenBurns = isOn) },
                pictures = listOf(picture),
                isChosen = current.kenBurns == isOn,
                seconds = if (isOn) DemoBeat.NORMAL else DemoBeat.SHORT,
            )
        },
    )

    private fun pairs() = DemoStep(
        CoreR.string.slideshow_pairs,
        listOf(true, false).map { isOn ->
            val second = listOf(DemoPicture.BALLOON).filter { isOn }
            DemoBeat(
                value = switchText(isOn),
                note = DemoText(CoreR.string.slideshow_pairs_hint),
                settings = base,
                pictures = listOf(DemoPicture.LIGHTHOUSE) + second,
                isChosen = current.pairPortraits == isOn,
            )
        },
    )

    /** The month below each picture shows whether they follow their dates. */
    private fun order(): DemoStep {
        val inOrder = listOf(DemoPicture.SEA, DemoPicture.MOUNTAINS, DemoPicture.MEADOW, DemoPicture.VILLAGE)
        val shuffled = listOf(2, 0, 3, 1).map(inOrder::get)
        val overlays = OverlayKind.entries.fold(base.overlays.copy(photoDate = PhotoDateMode.ALWAYS)) { all, kind ->
            all.with(kind, all.placement(kind).copy(enabled = kind == OverlayKind.CAPTION))
        }
        val quick = base.slides { copy(transitionMillis = QUICK_TRANSITION_MILLIS) }.copy(
            appearance = base.appearance.copy(layout = FrameLayout.PHOTO),
            overlays = overlays,
        )
        val beats = listOf(true to shuffled, false to inOrder).flatMap { (isOn, pictures) ->
            pictures.map { picture ->
                DemoBeat(
                    value = switchText(isOn),
                    note = DemoText(CoreR.string.slideshow_shuffle_hint),
                    settings = quick,
                    pictures = listOf(picture),
                    isChosen = current.shuffle == isOn,
                    seconds = DemoBeat.QUICK,
                )
            }
        }
        return DemoStep(CoreR.string.slideshow_shuffle, beats)
    }
}

private fun FrameSettings.slides(change: SlideshowSettings.() -> SlideshowSettings) =
    copy(slideshow = slideshow.change())

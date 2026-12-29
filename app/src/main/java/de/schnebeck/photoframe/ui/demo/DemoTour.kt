// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.pages.AgendaTab
import de.schnebeck.photoframe.ui.pages.WeatherTab
import java.time.LocalTime

/** Text with its arguments, which can be texts and times of day themselves. */
class DemoText(@StringRes val id: Int, vararg val arguments: Any) {
    @Composable
    fun resolve(): String {
        val formats = rememberClockFormats()
        val values = arguments.map { argument ->
            when (argument) {
                is DemoText -> argument.resolve()
                is LocalTime -> formats.time.format(argument)
                else -> argument
            }
        }
        return stringResource(id, *values.toTypedArray())
    }
}

/** What covers the photo during a beat. */
sealed interface DemoCover {
    /** Whether the controls stand around what is on display. */
    val hasControls: Boolean
        get() = false

    data class Overview(override val hasControls: Boolean) : DemoCover

    data class Weather(val tab: WeatherTab, val hasMenu: Boolean) : DemoCover

    data class News(val scope: NewsScope) : DemoCover

    data object Quote : DemoCover

    data object Notes : DemoCover

    /** Day of the calendar with a note that has been read. */
    data object NoteDay : DemoCover

    data class Day(val isHoliday: Boolean) : DemoCover

    data class Agenda(val tab: AgendaTab) : DemoCover

    /** The photo itself with the controls. */
    data class Photos(val isFavorite: Boolean = false, val isAsking: Boolean = false) : DemoCover {
        override val hasControls = true
    }

    data object Folders : DemoCover

    data class Night(val hasClock: Boolean) : DemoCover
}

/** One moment of the demo: how the frame looks and what the bar below it says. */
class DemoBeat(
    /** Value of the setting or name of the page. */
    val value: DemoText,
    val note: DemoText?,
    val settings: FrameSettings,
    /** One picture, or two of them side by side. */
    val pictures: List<DemoPicture>,
    val cover: DemoCover? = null,
    /** Whether the frame is set up exactly like this. */
    val isChosen: Boolean = false,
    /** Whether the slideshow runs during this beat. */
    val isRunning: Boolean = cover == null,
    val seconds: Double = NORMAL,
    /** Whether the picture moves, as the first one of a video. */
    val isVideo: Boolean = false,
) {
    companion object {
        const val FLASH = 1.0
        const val QUICK = 1.7
        const val SHORT = 2.5
        const val NORMAL = 4.0
        const val LONG = 6.0
    }
}

/** A function or a setting with all of its values. */
class DemoStep(@StringRes val title: Int, val beats: List<DemoBeat>) {
    constructor(@StringRes title: Int, vararg beats: DemoBeat) : this(title, beats.toList())
}

/** All steps in a row; after the last one the demo starts again. */
class DemoTour(val steps: List<DemoStep>) {
    private class Place(val step: Int, val beat: DemoBeat)

    private val places = steps.flatMapIndexed { index, step -> step.beats.map { Place(index, it) } }

    val size: Int
        get() = places.size

    fun beat(index: Int): DemoBeat = places[index].beat

    /** Number of the step a beat belongs to, counted from 0. */
    fun stepOf(index: Int): Int = places[index].step

    fun next(index: Int): Int = (index + 1) % size

    fun nextStep(index: Int): Int = startOf((stepOf(index) + 1) % steps.size)

    /** The start of the running step, or of the one before it if this has just begun. */
    fun previousStep(index: Int): Int {
        val start = startOf(stepOf(index))
        return if (index > start) start else startOf((stepOf(index) + steps.size - 1) % steps.size)
    }

    private fun startOf(step: Int): Int = places.indexOfFirst { it.step == step }
}

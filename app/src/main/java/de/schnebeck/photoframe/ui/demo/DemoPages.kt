// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.annotation.StringRes
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.ui.pages.AgendaTab
import de.schnebeck.photoframe.ui.pages.WeatherTab
import java.time.LocalTime

private const val MINUTES_PER_HOUR = 60

/** Steps for the pages above the photo, for standby and for what works in the background. */
class DemoPages(private val base: FrameSettings) {
    fun steps(): List<DemoStep> = listOf(
        DemoStep(
            CoreR.string.page_overview,
            page(intervalText(Interlude.OVERVIEW), R.string.demo_overview_hint, DemoCover.Overview(false)),
            page(DemoText(R.string.demo_menu), R.string.demo_menu_hint, DemoCover.Overview(true)),
        ),
        DemoStep(
            CoreR.string.overlay_weather,
            WeatherTab.entries.map { tab ->
                val value = DemoText(R.string.text_pair, DemoText(tab.title), intervalText(Interlude.WEATHER))
                val hasMenu = tab != WeatherTab.TODAY
                page(value, R.string.demo_weather_hint, DemoCover.Weather(tab, hasMenu))
            },
        ),
        DemoStep(
            CoreR.string.news_title,
            page(intervalText(Interlude.NEWS), R.string.demo_news_hint, DemoCover.News(NewsScope.REGION)),
            secondPage(intervalText(Interlude.NEWS), R.string.demo_news_hint, DemoCover.News(NewsScope.HOME)),
        ),
        DemoStep(
            CoreR.string.quotes_title,
            page(intervalText(Interlude.QUOTE), CoreR.string.interlude_quote_hint, DemoCover.Quote),
        ),
        DemoStep(
            R.string.demo_notes,
            page(DemoText(R.string.demo_notes_value), R.string.demo_notes_hint, DemoCover.Notes),
            page(DemoText(R.string.demo_notes_later), R.string.demo_notes_later_hint, DemoCover.NoteDay),
        ),
        DemoStep(
            R.string.demo_day,
            page(DemoText(R.string.agenda_birthdays), R.string.demo_day_hint, DemoCover.Day(isHoliday = false)),
            secondPage(DemoText(R.string.agenda_holidays), R.string.demo_day_hint, DemoCover.Day(isHoliday = true)),
        ),
        DemoStep(
            CoreR.string.overlay_birthdays,
            AgendaTab.entries.mapIndexed { index, tab ->
                val seconds = if (index == 0) DemoBeat.NORMAL else DemoBeat.SHORT
                page(DemoText(tab.title), R.string.demo_agenda_hint, DemoCover.Agenda(tab), seconds)
            },
        ),
        photoMode(),
        DemoStep(R.string.folder_favorites, page(weightText(), R.string.demo_favorites_hint, DemoCover.Folders)),
        playState(),
        standby(),
        background(),
    )

    private fun page(value: DemoText, @StringRes note: Int, cover: DemoCover, seconds: Double = DemoBeat.NORMAL) =
        DemoBeat(value, DemoText(note), base, listOf(DemoPicture.MEADOW), cover, seconds = seconds)

    /** Looks like the one before it, so a shorter time is enough. */
    private fun secondPage(value: DemoText, @StringRes note: Int, cover: DemoCover) =
        page(value, note, cover, DemoBeat.SHORT)

    private fun photoMode(): DemoStep {
        fun beat(@StringRes value: Int, picture: DemoPicture, cover: DemoCover) = DemoBeat(
            DemoText(value), DemoText(R.string.demo_photos_hint), base, listOf(picture), cover,
        )
        return DemoStep(
            R.string.overview_photos,
            beat(R.string.action_next, DemoPicture.SEA, DemoCover.Photos()),
            beat(R.string.action_next, DemoPicture.MOUNTAINS, DemoCover.Photos()),
            beat(R.string.photo_favorite, DemoPicture.MOUNTAINS, DemoCover.Photos(isFavorite = true)),
            beat(R.string.photo_hide, DemoPicture.MEADOW, DemoCover.Photos(isAsking = true)),
        )
    }

    private fun playState() = DemoStep(
        R.string.demo_state,
        listOf(R.string.demo_state_running to true, R.string.demo_state_paused to false).map { (value, isRunning) ->
            DemoBeat(
                DemoText(value), DemoText(R.string.demo_state_hint), base, listOf(DemoPicture.SEA),
                isRunning = isRunning,
            )
        },
    )

    private fun standby(): DemoStep {
        val standby = base.standby
        val schedule = if (standby.scheduleEnabled) {
            DemoText(R.string.demo_schedule, timeOf(standby.onMinute), timeOf(standby.offMinute))
        } else {
            switchText(isOn = false)
        }
        fun beat(title: DemoText, @StringRes note: Int, isOn: Boolean, hasClock: Boolean) = DemoBeat(
            title, DemoText(note), base, listOf(DemoPicture.VILLAGE), DemoCover.Night(hasClock), isChosen = isOn,
        )
        fun named(@StringRes name: Int, value: DemoText) = DemoText(R.string.text_pair, DemoText(name), value)
        return DemoStep(
            R.string.settings_standby,
            beat(
                named(CoreR.string.standby_schedule, schedule), CoreR.string.standby_schedule_hint,
                standby.scheduleEnabled, hasClock = false,
            ),
            beat(
                DemoText(CoreR.string.light_enabled),
                CoreR.string.light_enabled_hint,
                base.light.enabled,
                hasClock = false,
            ),
            beat(
                DemoText(CoreR.string.standby_night_clock), CoreR.string.standby_night_clock_hint,
                standby.nightClock, hasClock = true,
            ),
        )
    }

    /** These functions have no look of their own; the bar explains them while the slideshow runs. */
    private fun background(): DemoStep {
        fun beat(value: DemoText, @StringRes note: Int, picture: DemoPicture, isOn: Boolean) =
            DemoBeat(value, DemoText(note), base, listOf(picture), isChosen = isOn)
        val interval = DemoText(CoreR.string.interlude_every, durationText(base.syncIntervalMinutes))
        val sync = DemoText(R.string.text_pair, DemoText(R.string.connection_sync), interval)
        return DemoStep(
            R.string.settings_device,
            beat(sync, R.string.demo_sync_hint, DemoPicture.MOUNTAINS, isOn = true),
            beat(
                DemoText(R.string.device_autostart), R.string.device_autostart_hint, DemoPicture.MEADOW, base.autostart,
            ),
            beat(
                DemoText(R.string.device_keep_in_front), R.string.device_keep_in_front_hint, DemoPicture.VILLAGE,
                base.keepInFront,
            ),
            beat(DemoText(R.string.transfer_title), R.string.transfer_hint, DemoPicture.SEA, isOn = false),
        )
    }

    private fun weightText(): DemoText = when (val weight = base.slideshow.favoriteWeight) {
        1 -> DemoText(R.string.favorites_like_others)
        else -> DemoText(R.string.favorites_times, weight)
    }

    private fun intervalText(kind: Interlude): DemoText = when (val minutes = base.interludes.minutes(kind)) {
        InterludeSettings.ON_REQUEST -> DemoText(CoreR.string.interlude_on_request)
        else -> DemoText(CoreR.string.interlude_every, durationText(minutes))
    }

    private fun durationText(minutes: Int): DemoText = if (minutes < MINUTES_PER_HOUR) {
        DemoText(CoreR.string.duration_minutes, minutes)
    } else {
        DemoText(CoreR.string.duration_hours, minutes / MINUTES_PER_HOUR)
    }

    private fun timeOf(minute: Int): LocalTime = LocalTime.MIN.plusMinutes(minute.toLong())
}

/** The frame with the settings [base] as it is, then one step for each function and setting. */
fun demoTour(occasion: DemoOccasion, base: FrameSettings, isLandscape: Boolean): DemoTour {
    val start = DemoBeat(
        DemoText(occasion.startValue), DemoText(occasion.startHint), base, listOf(DemoPicture.SEA),
        isChosen = occasion == DemoOccasion.SETTINGS, seconds = DemoBeat.LONG,
    )
    val slides = DemoSlides(base, isLandscape).steps()
    val look = DemoLook(base, isLandscape).steps()
    return DemoTour(listOf(DemoStep(R.string.demo_start, start)) + slides + look + DemoPages(base).steps())
}

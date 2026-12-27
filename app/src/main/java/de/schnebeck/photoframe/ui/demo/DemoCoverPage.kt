// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.slideshow.FAVORITES_FOLDER
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import de.schnebeck.photoframe.ui.common.rememberSpecialDays
import de.schnebeck.photoframe.ui.day.DaySceneView
import de.schnebeck.photoframe.ui.notes.NotesPage
import de.schnebeck.photoframe.ui.overlay.rememberFrameInfo
import de.schnebeck.photoframe.ui.overlay.rememberWeatherPlace
import de.schnebeck.photoframe.ui.pages.AgendaPage
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.InformationPage
import de.schnebeck.photoframe.ui.pages.LocalPageMenu
import de.schnebeck.photoframe.ui.pages.MorePage
import de.schnebeck.photoframe.ui.pages.NewsPage
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PhotosContent
import de.schnebeck.photoframe.ui.pages.PhotosPage
import de.schnebeck.photoframe.ui.pages.WeatherPage
import de.schnebeck.photoframe.ui.standby.StandbyOverlay
import de.schnebeck.photoframe.ui.standby.StandbyState

private object NoActions : FrameActions {
    override fun open(page: FramePage) = Unit

    override fun close() = Unit

    override fun previousPhoto() = Unit

    override fun nextPhoto() = Unit

    override fun togglePlaying() = Unit

    override fun setFavorite(photo: Photo, isFavorite: Boolean) = Unit

    override fun hide(photo: Photo) = Unit

    override fun selectFolder(folder: String?) = Unit

    override fun openSettings() = Unit
}

/** The page of the frame that belongs to the beat. */
@Composable
fun DemoCoverPage(moment: DemoMoment, isPlaying: Boolean, player: DemoPlayer) {
    val settings = moment.beat.settings
    val colors = PageColors.of(settings.appearance.paper)
    val now = rememberCurrentMinute()
    val info = rememberFrameInfo()
    val days = rememberSpecialDays(info, now.toLocalDate())
    when (val cover = moment.beat.cover) {
        null -> Unit
        is DemoCover.Overview -> WithMenu(cover.hasMenu) {
            InformationPage(FramePage.Overview, hasPhotos = true, settings, colors, NoActions)
        }
        is DemoCover.Weather -> WithMenu(cover.hasMenu) {
            WeatherPage(info.weather, hasPlace = true, rememberWeatherPlace()?.name, now, {}, cover.tab)
        }
        is DemoCover.News -> WithMenu(isShown = false) {
            NewsPage(info.news, now, colors, onClose = {}, cover.scope)
        }
        DemoCover.Notes -> {
            val context = LocalContext.current
            val notes = remember(context) { DemoInfo.notes(context) }
            NotesPage(notes, now, colors, isAwake = true, onConfirm = {})
        }
        DemoCover.Quote -> {
            val scene by player.scene.collectAsStateWithLifecycle()
            WithMenu(isShown = false) { DaySceneView(scene, onRepeat = {}, onClose = {}) }
        }
        is DemoCover.Day -> {
            val day = days.upcoming.first {
                if (cover.isHoliday) it.holidays.isNotEmpty() else it.birthdays.isNotEmpty()
            }
            InformationPage(FramePage.Day(day.date), hasPhotos = true, settings, colors, NoActions)
        }
        is DemoCover.Agenda -> AgendaPage(days, colors, {}, cover.tab)
        is DemoCover.Photos -> {
            val content = PhotosContent(moment.slide, moment.previous, moment.next, isPlaying)
            PhotosPage(content, colors, NoActions, cover.isAsking)
        }
        DemoCover.Folders -> MorePage(
            folders = listOf(FAVORITES_FOLDER),
            activeFolder = FAVORITES_FOLDER,
            hasNotes = false,
            colors = colors,
            actions = NoActions,
        )
        is DemoCover.Night -> StandbyOverlay(StandbyState(isStandby = true, showsClock = cover.hasClock), onWake = {})
    }
}

@Composable
private fun WithMenu(isShown: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPageMenu provides isShown, content)

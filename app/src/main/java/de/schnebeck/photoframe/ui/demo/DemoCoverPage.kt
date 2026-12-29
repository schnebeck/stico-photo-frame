// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.slideshow.FAVORITES_FOLDER
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import de.schnebeck.photoframe.ui.common.rememberSpecialDays
import de.schnebeck.photoframe.ui.controls.ControlsContent
import de.schnebeck.photoframe.ui.controls.ControlsLayer
import de.schnebeck.photoframe.ui.controls.LiftedPage
import de.schnebeck.photoframe.ui.day.DaySceneView
import de.schnebeck.photoframe.ui.notes.NotesPage
import de.schnebeck.photoframe.ui.overlay.rememberFrameInfo
import de.schnebeck.photoframe.ui.overlay.rememberReadNotes
import de.schnebeck.photoframe.ui.overlay.rememberWeatherPlace
import de.schnebeck.photoframe.ui.pages.AgendaPage
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.InformationPage
import de.schnebeck.photoframe.ui.pages.LocalPageMenu
import de.schnebeck.photoframe.ui.pages.MorePage
import de.schnebeck.photoframe.ui.pages.NewsPage
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.WeatherPage
import de.schnebeck.photoframe.ui.standby.StandbyOverlay
import de.schnebeck.photoframe.ui.standby.StandbyState
import java.time.ZoneId

private object NoActions : FrameActions {
    override fun open(page: FramePage) = Unit

    override fun close() = Unit

    override fun browse(isForward: Boolean) = Unit

    override fun togglePlaying() = Unit

    override fun setFavorite(photo: Photo, isFavorite: Boolean) = Unit

    override fun hide(photo: Photo) = Unit

    override fun playWithSound() = Unit

    override fun selectFolder(folder: String?) = Unit

    override fun openSettings() = Unit
}

/** The page of the frame that belongs to the beat. */
@Composable
fun DemoCoverPage(moment: DemoMoment, lift: () -> Float, player: DemoPlayer) {
    val settings = moment.beat.settings
    val colors = PageColors.of(settings.appearance.paper)
    val now = rememberCurrentMinute()
    val info = rememberFrameInfo()
    val days = rememberSpecialDays(info, rememberReadNotes(), now.toLocalDate())
    when (val cover = moment.beat.cover) {
        null, is DemoCover.Photos -> Unit
        is DemoCover.Overview -> LiftedPage(settings.appearance.paper, lift) {
            WithMenu(isShown = false) {
                InformationPage(FramePage.Overview, hasPhotos = true, settings, colors, NoActions)
            }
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
        DemoCover.NoteDay -> {
            val day = rememberReadNotes().first().dayIn(ZoneId.systemDefault())
            InformationPage(FramePage.Day(day), hasPhotos = true, settings, colors, NoActions)
        }
        DemoCover.Quote -> {
            val scene by player.scene.collectAsStateWithLifecycle()
            WithMenu(isShown = false) { DaySceneView(scene) }
        }
        is DemoCover.Day -> {
            val day = days.upcoming.first {
                if (cover.isHoliday) it.holidays.isNotEmpty() else it.birthdays.isNotEmpty()
            }
            InformationPage(FramePage.Day(day.date), hasPhotos = true, settings, colors, NoActions)
        }
        is DemoCover.Agenda -> AgendaPage(days, colors, {}, cover.tab)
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

/** The controls around the photo or the overview, as far as [lift] says. */
@Composable
fun DemoControls(moment: DemoMoment, isPlaying: Boolean, lift: State<Float>) {
    // The controls keep what they show while they go away
    var base by remember { mutableStateOf(moment) }
    val hasControls = moment.beat.cover?.hasControls == true
    if (hasControls && base !== moment) {
        base = moment
    }
    val isVisible by remember(lift) { derivedStateOf { lift.value > 0f } }
    if (!isVisible && !hasControls) {
        return
    }
    val photos = base.beat.cover as? DemoCover.Photos
    val content = ControlsContent(
        slide = base.slide.takeIf { photos != null },
        previous = base.previous,
        next = base.next,
        isPlaying = isPlaying,
        hasNews = true,
        hasQuote = true,
    )
    val isAsking = photos?.isAsking == true
    ControlsLayer(content, base.beat.settings, { lift.value }, NoActions, onEnlarge = {}, isAsking)
}

@Composable
private fun WithMenu(isShown: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPageMenu provides isShown, content)

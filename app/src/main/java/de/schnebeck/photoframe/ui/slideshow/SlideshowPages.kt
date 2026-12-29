// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import de.schnebeck.photoframe.ui.controls.ControlsContent
import de.schnebeck.photoframe.ui.controls.ControlsLayer
import de.schnebeck.photoframe.ui.controls.LiftedPage
import de.schnebeck.photoframe.ui.controls.PhotoTurn
import de.schnebeck.photoframe.ui.day.DaySceneView
import de.schnebeck.photoframe.ui.notes.KeptNotesPage
import de.schnebeck.photoframe.ui.notes.NotesPage
import de.schnebeck.photoframe.ui.notes.RepeatedNotePage
import de.schnebeck.photoframe.ui.overlay.rememberFrameInfo
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.FramePageLayer
import de.schnebeck.photoframe.ui.pages.InformationPage
import de.schnebeck.photoframe.ui.pages.LocalPageMenu
import de.schnebeck.photoframe.ui.pages.MorePage
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PageView
import de.schnebeck.photoframe.ui.pages.hasHeadlines

/**
 * The page that is open above the photo, with the data it shows, and the controls as far as [lift] says.
 * They stand around the [row] of photos, or move it during a [turn].
 */
@Composable
fun SlideshowPages(
    view: PageView,
    lift: State<Float>,
    row: PhotoRow,
    turn: PhotoTurn?,
    viewModel: SlideshowViewModel,
    settings: FrameSettings,
    isAwake: Boolean,
    onOpenSettings: () -> Unit,
) {
    val actions = remember(viewModel, onOpenSettings) { FrameConnection(viewModel, onOpenSettings) }
    val pages = viewModel.pages
    FramePageLayer(
        view = view,
        settings = settings.interludes,
        onTouch = pages::onTouched,
        onTimeOver = pages::onTimeOver,
        onSwipe = { viewModel.leafing.onSwipe(it, view.hasControls) },
        controls = { Controls(view, lift, row, turn, viewModel, settings, actions) },
    ) { open ->
        if (open.isPicture) {
            LiftedPage(settings.appearance.paper, { lift.value }) {
                CompositionLocalProvider(LocalPageMenu provides false) {
                    Page(open.page, viewModel, settings, isAwake, actions)
                }
            }
        } else {
            Page(open.page, viewModel, settings, isAwake, actions)
        }
    }
}

@Composable
private fun Page(
    page: FramePage,
    viewModel: SlideshowViewModel,
    settings: FrameSettings,
    isAwake: Boolean,
    actions: FrameActions,
) {
    val colors = PageColors.of(settings.appearance.paper)
    val shown by viewModel.shown.collectAsStateWithLifecycle()
    when (page) {
        // The slideshow itself shows the photo. Without one there is nothing to control
        FramePage.Photos -> if (shown == null) {
            LaunchedEffect(Unit) { actions.open(FramePage.Overview) }
        }
        FramePage.More -> {
            val folders by viewModel.folders.collectAsStateWithLifecycle()
            val activeFolder by viewModel.activeFolder.collectAsStateWithLifecycle()
            val kept by viewModel.notes.kept.collectAsStateWithLifecycle()
            MorePage(folders, activeFolder, hasNotes = kept.isNotEmpty(), colors, actions)
        }
        FramePage.Notes -> {
            val unread by viewModel.notes.unread.collectAsStateWithLifecycle()
            NotesPage(unread, rememberCurrentMinute(), colors, isAwake, viewModel.notes::confirm)
        }
        FramePage.KeptNotes -> {
            val kept by viewModel.notes.kept.collectAsStateWithLifecycle()
            KeptNotesPage(kept, rememberCurrentMinute(), colors, actions::close)
        }
        is FramePage.RepeatedNote -> RepeatedNotePage(page.note, rememberCurrentMinute(), colors, actions::close)
        FramePage.Quote -> {
            val scene by viewModel.pages.scene.collectAsStateWithLifecycle()
            DaySceneView(scene)
        }
        else -> InformationPage(page, hasPhotos = shown != null, settings, colors, actions)
    }
}

@Composable
private fun Controls(
    view: PageView,
    lift: State<Float>,
    row: PhotoRow,
    turn: PhotoTurn?,
    viewModel: SlideshowViewModel,
    settings: FrameSettings,
    actions: FrameActions,
) {
    // The controls keep what they show while they go away
    var base by remember { mutableStateOf(view.shown) }
    if (view.hasControls && base != view.shown) {
        base = view.shown
    }
    val isVisible by remember(lift) { derivedStateOf { lift.value > 0f } }
    if (!isVisible && !view.hasControls) {
        return
    }
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val info = rememberFrameInfo()
    val open = base ?: return
    val content = ControlsContent(
        slide = row.slide.takeUnless { open.isPicture },
        previous = row.around.previous,
        next = row.around.next,
        isPlaying = isPlaying,
        hasNews = settings.interludes.hasNews && info.hasHeadlines(),
        hasQuote = settings.interludes.hasQuote && info.hasQuote,
    )
    val enlarge = {
        when (open.page) {
            FramePage.Photos -> actions.close()
            // The scene plays on in its full size
            FramePage.Quote -> view.touches.hideMenu()
            else -> actions.open(open.page)
        }
    }
    ControlsLayer(content, settings, { lift.value }, actions, enlarge, turn = turn)
}

private class FrameConnection(
    private val viewModel: SlideshowViewModel,
    private val onOpenSettings: () -> Unit,
) : FrameActions {
    override fun open(page: FramePage) = viewModel.pages.open(page)

    override fun close() = viewModel.pages.close()

    override fun browse(isForward: Boolean) = viewModel.leafing.onBrowse(isForward)

    override fun togglePlaying() = viewModel.onTogglePlaying()

    override fun setFavorite(photo: Photo, isFavorite: Boolean) = viewModel.onFavoriteChanged(photo, isFavorite)

    override fun hide(photo: Photo) = viewModel.onHide(photo)

    override fun playWithSound() {
        viewModel.shown.value?.slide?.let { viewModel.onSoundSwitched(it.id, isOn = true) }
    }

    /** Closes the page, so that the photos of the folder are visible at once. */
    override fun selectFolder(folder: String?) {
        viewModel.onFolderSelected(folder)
        close()
    }

    override fun openSettings() {
        close()
        onOpenSettings()
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import de.schnebeck.photoframe.ui.day.DaySceneView
import de.schnebeck.photoframe.ui.notes.KeptNotesPage
import de.schnebeck.photoframe.ui.notes.NotesPage
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.FramePageLayer
import de.schnebeck.photoframe.ui.pages.InformationPage
import de.schnebeck.photoframe.ui.pages.MorePage
import de.schnebeck.photoframe.ui.pages.OpenPage
import de.schnebeck.photoframe.ui.pages.PageColors
import de.schnebeck.photoframe.ui.pages.PhotosContent
import de.schnebeck.photoframe.ui.pages.PhotosPage
import kotlin.time.Duration.Companion.seconds

/** The page that is open above the photo, with the data it shows. */
@Composable
fun SlideshowPages(
    open: OpenPage?,
    viewModel: SlideshowViewModel,
    settings: FrameSettings,
    isAwake: Boolean,
    onOpenSettings: () -> Unit,
) {
    val colors = PageColors.of(settings.appearance.paper)
    val actions = remember(viewModel, onOpenSettings) { FrameConnection(viewModel, onOpenSettings) }
    val pages = viewModel.pages
    FramePageLayer(open, settings.interludes.pageSeconds.seconds, pages::onTouched, actions::close) { page ->
        when (page) {
            FramePage.Photos -> PhotosOf(viewModel, colors, actions)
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
            FramePage.Quote -> {
                val scene by viewModel.pages.scene.collectAsStateWithLifecycle()
                DaySceneView(scene, onRepeat = { actions.open(FramePage.Quote) }, actions::close)
            }
            else -> {
                val shown by viewModel.shown.collectAsStateWithLifecycle()
                InformationPage(page, hasPhotos = shown != null, settings, colors, actions)
            }
        }
    }
}

@Composable
private fun PhotosOf(viewModel: SlideshowViewModel, colors: PageColors, actions: FrameActions) {
    val slide by viewModel.shown.collectAsStateWithLifecycle()
    val neighbours by viewModel.neighbours.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val shown = slide
    if (shown == null) {
        // The last photo has been hidden, so there is nothing left to choose from
        LaunchedEffect(Unit) { actions.open(FramePage.Overview) }
    } else {
        PhotosPage(PhotosContent(shown, neighbours.first, neighbours.second, isPlaying), colors, actions)
    }
}

private class FrameConnection(
    private val viewModel: SlideshowViewModel,
    private val onOpenSettings: () -> Unit,
) : FrameActions {
    override fun open(page: FramePage) = viewModel.pages.open(page)

    override fun close() = viewModel.pages.close()

    override fun previousPhoto() = viewModel.onPrevious()

    override fun nextPhoto() = viewModel.onNext()

    override fun togglePlaying() = viewModel.onTogglePlaying()

    override fun setFavorite(photo: Photo, isFavorite: Boolean) = viewModel.onFavoriteChanged(photo, isFavorite)

    override fun hide(photo: Photo) = viewModel.onHide(photo)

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

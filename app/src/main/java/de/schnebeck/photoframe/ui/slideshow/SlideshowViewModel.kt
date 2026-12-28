// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.info.InfoRepository
import de.schnebeck.photoframe.data.link.ClientStore
import de.schnebeck.photoframe.data.link.DisplayTarget
import de.schnebeck.photoframe.data.link.RemoteDisplay
import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.SyncCoordinator
import de.schnebeck.photoframe.data.sync.SyncStatus
import de.schnebeck.photoframe.domain.model.BackgroundStyle
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.slideshow.FAVORITES_FOLDER
import de.schnebeck.photoframe.domain.slideshow.KenBurnsPlanner
import de.schnebeck.photoframe.domain.slideshow.PlaylistInput
import de.schnebeck.photoframe.domain.slideshow.Slide
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.OpenPage
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Runs the slideshow: order of the slides, loading ahead and the time each slide stays. */
class SlideshowViewModel(
    photos: PhotoRepository,
    private val settingsRepository: SettingsRepository,
    sync: SyncCoordinator,
    private val loader: SlideLoader,
    info: InfoRepository,
    private val marks: PhotoMarkStore,
    clients: ClientStore,
    private val display: RemoteDisplay,
    noteRepository: NoteRepository,
) : ViewModel(), DisplayTarget {
    private val kenBurns = KenBurnsPlanner()
    private val viewport = MutableStateFlow<Viewport?>(null)
    private val queue = PhotoQueue()
    private val mutableShown = MutableStateFlow<LoadedSlide?>(null)
    private val mutablePlaying = MutableStateFlow(true)
    private val mutableTimer = MutableStateFlow<SlideTimer?>(null)
    private val isAwake = MutableStateFlow(true)
    private var preparation: Job? = null

    val settings: StateFlow<FrameSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Configured folders, clients with photos, and the photos with a heart as soon as there are any. */
    val folders: StateFlow<List<String>> = combine(
        settingsRepository.sources,
        clients.config,
        photos.photos,
    ) { sources, link, list ->
        val filled = link.photoFolders.keys.intersect(list.map { it.folder }.toSet())
        sources.folders + filled + listOf(FAVORITES_FOLDER).filter { list.any(Photo::isFavorite) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Chosen folder, or null for all folders and for a choice that is not available. */
    val activeFolder: StateFlow<String?> = combine(settings, folders) { current, available ->
        current?.slideshow?.activeFolder?.takeIf { it in available }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val syncStatus: StateFlow<SyncStatus> = sync.status
    val shown: StateFlow<LoadedSlide?> = mutableShown.asStateFlow()
    val isPlaying: StateFlow<Boolean> = mutablePlaying.asStateFlow()

    /** Null while the slideshow stands still. */
    val timer: StateFlow<SlideTimer?> = mutableTimer.asStateFlow()

    val pages = PageDirector(viewModelScope, info.info, { settings.value?.interludes }) { picture ->
        viewport.value?.let { loader.loadDayPicture(picture, it) }
    }

    /** The slides before and after what is on display. */
    val neighbours: StateFlow<Pair<Slide?, Slide?>> = queue.neighbours(pages.page.map { it.isCovering() })
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null to null)

    /** Time of one slide together with its transition. */
    private val slideTime = settings.filterNotNull()
        .map { it.slideshow.displaySeconds.seconds + it.slideshow.transitionMillis.milliseconds }
        .distinctUntilChanged()

    /** A photo that somebody has just sent to the display is not covered at once. */
    val notes = NoteDesk(
        viewModelScope,
        noteRepository,
        pages,
        combine(queue.wished, slideTime) { wish, time -> if (wish == null) Duration.ZERO else time },
    )

    init {
        viewModelScope.launch {
            combine(
                photos.photos,
                settings.filterNotNull().map { it.slideshow },
                activeFolder,
                viewport.filterNotNull(),
            ) { list, slideshow, folder, view ->
                PlaylistInput.of(slideshow, list, folder, view.isLandscape)
            }.distinctUntilChanged().collect(queue::onInput)
        }
        viewModelScope.launch { loadCurrentSlides() }
        viewModelScope.launch { advanceInTime() }
        viewModelScope.launch {
            pages.page.collect { if (!it.isCovering()) queue.onUncovered() }
        }
    }

    fun onViewportChanged(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            viewport.value = Viewport(width, height)
        }
    }

    /** Shows the photo before or after what is on display, together with the controls. */
    fun onBrowse(isForward: Boolean) {
        preparation?.cancel()
        queue.browse(isForward, isCovered = pages.page.value.isCovering())
        if (pages.page.value?.page != FramePage.Photos) {
            pages.open(FramePage.Photos)
        }
    }

    private fun OpenPage?.isCovering(): Boolean = this?.isPicture == true

    override fun showPhoto(photo: Photo) {
        // In this order, because waiting notes would otherwise cover the photo at once
        queue.wish(photo)
        pages.close()
    }

    override suspend fun showPage(page: Interlude): Boolean = pages.openIfAvailable(page)

    override fun onNote() = notes.onArrival()

    /** Only an open slideshow can fulfil the wishes of the clients. */
    fun onOpenChanged(isOpen: Boolean) {
        if (isOpen) display.onOpened(this) else display.onClosed(this)
    }

    fun onTogglePlaying() = mutablePlaying.update { !it }

    /** In standby nothing is decoded and no slide changes. */
    fun onAwakeChanged(value: Boolean) {
        isAwake.value = value
        display.onAwakeChanged(value)
    }

    fun onFolderSelected(folder: String?) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(slideshow = it.slideshow.copy(activeFolder = folder)) }
        }
    }

    fun onFavoriteChanged(photo: Photo, isFavorite: Boolean) {
        viewModelScope.launch { marks.setFavorites(setOf(photo.id), isFavorite) }
    }

    /** The photo stays on the device and in the Nextcloud; only the slideshow leaves it out. */
    fun onHide(photo: Photo) {
        queue.next()
        viewModelScope.launch { marks.setHidden(setOf(photo.id), isHidden = true) }
    }

    private suspend fun loadCurrentSlides() {
        val hasBackdrop = settings.filterNotNull().map { it.appearance.background == BackgroundStyle.ADAPTIVE_BLUR }
        combine(queue.current, viewport.filterNotNull(), hasBackdrop, ::Triple)
            .distinctUntilChanged()
            .collectLatest { (current, view, withBackdrop) -> show(current, view, withBackdrop) }
    }

    private suspend fun show(slide: Slide?, view: Viewport, withBackdrop: Boolean) {
        if (slide == null) {
            mutableShown.value = null
            return
        }
        val motion = mutableShown.value?.takeIf { it.slide.id == slide.id }?.motion ?: kenBurns.next()
        val loaded = loader.load(slide, view, motion, withBackdrop)
        if (loaded == null) {
            delay(UNREADABLE_PAUSE)
            queue.next()
            return
        }
        mutableShown.value = loaded
        queue.upcoming?.let { loader.preload(it, view) }
    }

    private suspend fun advanceInTime() {
        val shownId = shown.map { it?.slide?.id }.distinctUntilChanged()
        val isRunning = combine(isPlaying, isAwake, pages.page) { playing, awake, page ->
            playing && awake && page == null
        }
        val moments = combine(shownId, slideTime, isRunning.distinctUntilChanged(), ::Triple)
        moments.collectLatest { (id, duration, running) ->
            mutableTimer.value = null
            while (id != null && running) {
                mutableTimer.value = SlideTimer(SystemClock.uptimeMillis(), duration)
                delay(duration)
                if (pages.openDue()) {
                    changeBelowPage()
                    return@collectLatest
                }
                queue.next()
            }
        }
    }

    /** The next photo waits below the page, once this has covered the current one. */
    private fun changeBelowPage() {
        preparation = viewModelScope.launch {
            delay(OpenPage.AUTOMATIC_FADE_MILLIS.milliseconds)
            queue.prepareNext(isCovered = pages.page.value.isCovering())
        }
    }

    private companion object {
        /** Keeps a series of unreadable files from running through at full speed. */
        val UNREADABLE_PAUSE = 2.seconds
    }
}

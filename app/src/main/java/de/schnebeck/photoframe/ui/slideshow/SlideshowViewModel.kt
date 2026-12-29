// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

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
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.domain.slideshow.Slide
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    private val sound = VideoSound()
    private val clock = SlideClock(sound)
    private val isAwake = MutableStateFlow(true)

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
    val place: StateFlow<RoundPlace?> = queue.placeOf(shown.map { it?.slide?.id })
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)
    val isPlaying: StateFlow<Boolean> = mutablePlaying.asStateFlow()

    /** Null while the slideshow stands still. */
    val timer: StateFlow<SlideTimer?> = clock.timer

    /** Slide whose video can be heard. */
    val loudSlide: StateFlow<String?> = sound.slide

    val pages = PageDirector(viewModelScope, info.info, { settings.value?.interludes }) { picture ->
        viewport.value?.let { loader.loadDayPicture(picture, it) }
    }

    val leafing = Leafing(viewModelScope, queue, pages)

    /** The photo on display with its neighbours. All of them change at the same moment. */
    val row: StateFlow<PhotoRow> =
        combine(shown, queue.surroundings(pages.page.map { it.isCovering() }), ::PhotoRow)
            .filter { it.isComplete }
            .stateIn(viewModelScope, SharingStarted.Eagerly, PhotoRow())

    /** Time of one photo together with its transition. */
    private val photoTime = settings.filterNotNull()
        .map { it.slideshow.displaySeconds.seconds + it.slideshow.transitionMillis.milliseconds }
        .distinctUntilChanged()

    /** A photo that somebody has just sent to the display is not covered at once. */
    val notes = NoteDesk(
        viewModelScope,
        noteRepository,
        pages,
        combine(queue.wished, photoTime) { wish, time -> if (wish == null) Duration.ZERO else time },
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
        viewModelScope.launch { runClock() }
        val isUncovered = pages.page.map { it == null }
        sound.follow(viewModelScope, shown.map { it?.slide?.id }, listOf(isAwake, isUncovered))
        viewModelScope.launch {
            pages.page.collect { if (!it.isCovering()) queue.onUncovered() }
        }
    }

    fun onViewportChanged(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            viewport.value = Viewport(width, height)
        }
    }

    override fun showPhoto(photo: Photo) {
        // In this order, because waiting notes would otherwise cover the photo at once
        queue.wish(photo)
        pages.close()
    }

    override suspend fun showPage(page: Interlude): Boolean = pages.openIfAvailable(page)

    override fun onNote() = notes.onArrival()

    override fun showNote(key: String): Boolean = notes.repeat(key)

    /** Only an open slideshow can fulfil the wishes of the clients. */
    fun onOpenChanged(isOpen: Boolean) {
        if (isOpen) display.onOpened(this) else display.onClosed(this)
    }

    fun onTogglePlaying() = mutablePlaying.update { !it }

    /** Only the video on display can be heard. It then begins again, in its full size and length. */
    fun onSoundSwitched(slideId: String, isOn: Boolean) {
        if (!isOn) {
            sound.stop()
        } else if (slideId == shown.value?.slide?.id) {
            pages.close()
            sound.start(slideId)
        }
    }

    fun onVideoEnded(slideId: String) = sound.onEnded(slideId)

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
        mutableShown.value = loaded.broughtBy(queue.swipe)
        queue.upcoming?.let { loader.preload(it, view) }
    }

    private suspend fun runClock() = clock.run(
        slide = shown.map { it?.slide },
        slideshow = settings.filterNotNull().map { it.slideshow },
        pace = combine(isPlaying, isAwake, pages.page) { playing, awake, page ->
            SlideshowPace(playing, isInSight = awake && page == null)
        },
        onHeard = queue::next,
        onTimeOver = ::onTimeOver,
    )

    private suspend fun onTimeOver(): Boolean {
        if (pages.openDue()) {
            leafing.prepareBelowPage()
            return false
        }
        queue.next()
        return true
    }

    private companion object {
        /** Keeps a series of unreadable files from running through at full speed. */
        val UNREADABLE_PAUSE = 2.seconds
    }
}

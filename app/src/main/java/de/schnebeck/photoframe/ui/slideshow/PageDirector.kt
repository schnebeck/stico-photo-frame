// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import android.os.SystemClock
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.info.DayPicture
import de.schnebeck.photoframe.domain.info.Quotes
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.domain.slideshow.InterludePlanner
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.day.DayScene
import de.schnebeck.photoframe.ui.day.DayScenePlayer
import de.schnebeck.photoframe.ui.day.LoadedDayPicture
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.OpenPage
import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Opens and closes the pages above the photos: after a tap, for a client, or by itself between two photos. */
class PageDirector(
    private val scope: CoroutineScope,
    private val info: Flow<FrameInfo>,
    private val settings: () -> InterludeSettings?,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val loadPicture: suspend (DayPicture) -> LoadedDayPicture?,
) {
    private val planner = InterludePlanner()
    private val scenes = DayScenePlayer()
    private var sceneJob: Job? = null
    private var touchedAtMillis: Long? = null
    private val mutablePage = MutableStateFlow<OpenPage?>(null)

    val page: StateFlow<OpenPage?> = mutablePage.asStateFlow()
    val scene: StateFlow<DayScene?> = scenes.scene

    private val pageTime: Duration
        get() = (settings() ?: InterludeSettings()).pageSeconds.seconds

    fun open(page: FramePage) {
        if (page == FramePage.Quote) {
            scope.launch { openQuote(isAutomatic = false) }
        } else {
            show(OpenPage(page))
        }
    }

    /** Opens the page [kind] if there is something to show on it, and returns whether that is the case. */
    suspend fun openIfAvailable(kind: Interlude): Boolean =
        kind in availableIn(info.first()) && openAsPicture(kind)

    /** Shows [page] like a picture of the slideshow, for a client. */
    fun present(page: FramePage) {
        show(OpenPage(page, isAutomatic = true))
    }

    fun close() {
        show(null)
    }

    /** Turns to the part before or after the open one and returns whether there is one. */
    fun turn(swipe: Swipe): Boolean {
        val part = mutablePage.value?.turned(swipe) ?: return false
        return show(part)
    }

    /** To be called when the time of the open page is over. Whoever has touched it has seen enough. */
    fun onTimeOver() {
        show(mutablePage.value?.takeIf { touchedAtMillis == null }?.next())
    }

    /** To be called with every touch on the open page. */
    fun onTouched() {
        touchedAtMillis = clock()
    }

    /** To be called at the end of a photo. Opens the page that is due and returns whether there is one. */
    suspend fun openDue(): Boolean {
        val interludes = settings() ?: return false
        val due = planner.next(interludes, availableIn(info.first()))
        return due != null && openAsPicture(due)
    }

    private suspend fun openAsPicture(kind: Interlude): Boolean = when (kind) {
        Interlude.OVERVIEW -> show(OpenPage(FramePage.Overview, isAutomatic = true))
        Interlude.WEATHER -> show(OpenPage(FramePage.Weather, isAutomatic = true))
        Interlude.NEWS -> openNews()
        Interlude.QUOTE -> openQuote(isAutomatic = true)
    }

    /** The parts of the news follow one another, because all of it at once would be too much to read. */
    private suspend fun openNews(): Boolean {
        val parts = info.first().news?.scopes(Instant.now()).orEmpty().map(FramePage::News)
        return parts.isNotEmpty() && show(OpenPage(parts.first(), isAutomatic = true, parts))
    }

    /** A page without content would only take the place of a photo. */
    private fun availableIn(info: FrameInfo): Set<Interlude> = setOfNotNull(
        Interlude.OVERVIEW,
        Interlude.WEATHER.takeIf { info.weather?.isCurrent(Instant.now()) == true },
        Interlude.NEWS.takeIf { info.news?.scopes(Instant.now())?.isNotEmpty() == true },
        Interlude.QUOTE.takeIf { info.hasQuote },
    )

    private fun show(next: OpenPage?): Boolean {
        if (next?.page != FramePage.Quote) {
            sceneJob?.cancel()
        }
        next?.page?.interlude?.let(planner::onShown)
        touchedAtMillis = null
        mutablePage.value = next
        return next != null
    }

    /** Returns false if neither quote nor picture can be shown. */
    private suspend fun openQuote(isAutomatic: Boolean): Boolean {
        val today = info.first()
        val quote = Quotes.ofDay(today.quotes, LocalDate.now())
        val picture = today.picture?.let { loadPicture(it) }
        // An unusable picture must not keep the other pages from having their turn
        planner.onShown(Interlude.QUOTE)
        if (quote == null && picture == null) {
            return false
        }
        // The old scene has to be over, because its end clears the display
        sceneJob?.cancelAndJoin()
        show(OpenPage(FramePage.Quote, isAutomatic))
        sceneJob = scope.launch {
            scenes.play(quote, picture, pageTime)
            awaitRestOfHand()
            close()
        }
        return true
    }

    /** The end of the scene must not take the buttons away from a finger on its way to them. */
    private suspend fun awaitRestOfHand() {
        while (true) {
            val touchedAt = touchedAtMillis ?: return
            val left = OpenPage.MENU_TIME - (clock() - touchedAt).milliseconds
            if (left <= Duration.ZERO) {
                return
            }
            delay(left)
        }
    }
}

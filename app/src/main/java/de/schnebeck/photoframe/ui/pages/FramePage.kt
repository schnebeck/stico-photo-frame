// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.common.beside
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Pages that cover the photo. */
sealed class FramePage(
    /** Pages with much to read stay longer after a touch than the others. */
    val patience: Int = 1,
    /** Kind of this page if it can appear by itself. */
    val interlude: Interlude? = null,
) {
    data object Overview : FramePage(interlude = Interlude.OVERVIEW)

    data object Weather : FramePage(patience = 2, interlude = Interlude.WEATHER)

    data object Agenda : FramePage(patience = 2)

    data class Day(val date: LocalDate) : FramePage()

    /** The photo on display with the controls around it. */
    data object Photos : FramePage()

    /** Folders and settings. */
    data object More : FramePage()

    /** Begins with [first], or without it with the first part there is. */
    data class News(val first: NewsScope? = null) : FramePage(patience = 3, interlude = Interlude.NEWS)

    /** Notes nobody has confirmed yet. */
    data object Notes : FramePage()

    /** Notes somebody has already confirmed. */
    data object KeptNotes : FramePage(patience = 2)

    /** One of the confirmed notes, which its sender wants to be seen once more. */
    data class RepeatedNote(val note: FrameNote) : FramePage(patience = 2)

    /** Quote and picture of the day; the page ends together with its scene. */
    data object Quote : FramePage(interlude = Interlude.QUOTE)
}

/** A page on display. Every opening is an object of its own, because each one starts from the beginning. */
class OpenPage(
    val page: FramePage,
    /** The page has appeared without a touch and takes its place in the slideshow like a photo. */
    val isAutomatic: Boolean = false,
    /** Pages that belong together with this one, in their order. */
    private val parts: List<FramePage> = listOf(page),
    /** Movement of the hand that has led to this part. */
    val swipe: Swipe? = null,
) {
    /** The page whose turn is next, or null after the last one. */
    fun next(): OpenPage? = parts.beside(page, Swipe.FORWARD)?.let { OpenPage(it, isAutomatic, parts) }

    /** The part a [swipe] leads to, or null if there is none. */
    fun turned(swipe: Swipe): OpenPage? = parts.beside(page, swipe)?.let { OpenPage(it, isAutomatic, parts, swipe) }

    /** A page among the photos is a picture like them and has no buttons of its own. */
    val isPicture: Boolean
        get() = isAutomatic || page == FramePage.Quote

    /** Pictures get the controls after a touch; the other pages have their own buttons. */
    val canHaveControls: Boolean
        get() = isPicture || page == FramePage.Photos

    val fadeMillis: Int
        get() = if (isAutomatic) AUTOMATIC_FADE_MILLIS else FADE_MILLIS

    /** Time without a touch until the page closes, or null if it closes with its scene or a confirmation. */
    fun openTime(settings: InterludeSettings, isTouched: Boolean): Duration? = when {
        page == FramePage.Quote || page == FramePage.Notes -> null
        isAutomatic && page is FramePage.News && !isTouched -> settings.newsSeconds.seconds
        isAutomatic -> settings.pageSeconds.seconds
        else -> settings.pageSeconds.seconds * page.patience
    }

    /** Time without a touch after which the buttons go away again, or null if they stay with the page. */
    val menuTime: Duration?
        get() = MENU_TIME.takeIf { page == FramePage.Quote }

    companion object {
        const val AUTOMATIC_FADE_MILLIS = 1_500
        const val FADE_MILLIS = 300

        /** Time the controls need to come; shorter than the pause in which a page ignores touches. */
        const val LIFT_MILLIS = 400

        /** Time the menu of a running scene waits for the next touch. */
        val MENU_TIME = 15.seconds
    }
}

/** What the buttons of the pages can trigger. */
interface FrameActions {
    fun open(page: FramePage)

    fun close()

    /** Goes to the photo before or after what is on display. */
    fun browse(isForward: Boolean)

    fun togglePlaying()

    fun setFavorite(photo: Photo, isFavorite: Boolean)

    fun hide(photo: Photo)

    /** Plays the video on display again, this time with its sound. */
    fun playWithSound()

    fun selectFolder(folder: String?)

    fun openSettings()
}

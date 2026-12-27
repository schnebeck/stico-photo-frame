// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.Photo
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

    /** Large photo with those before and after it. */
    data object Photos : FramePage()

    /** Folders and settings. */
    data object More : FramePage()

    /** Quote and picture of the day; the page ends together with its scene. */
    data object Quote : FramePage(interlude = Interlude.QUOTE)
}

/** A page on display. Every opening is an object of its own, because each one starts from the beginning. */
class OpenPage(
    val page: FramePage,
    /** The page has appeared without a touch and takes its place in the slideshow like a photo. */
    val isAutomatic: Boolean = false,
) {
    /** A page among the photos is a picture like them; it shows its buttons only after a touch. */
    val startsWithMenu: Boolean
        get() = !isAutomatic && page != FramePage.Quote

    val fadeMillis: Int
        get() = if (isAutomatic) AUTOMATIC_FADE_MILLIS else FADE_MILLIS

    /** Time until the page closes, or null if it closes with its scene. */
    fun openTime(base: Duration, isTouched: Boolean): Duration? = when {
        page == FramePage.Quote -> null
        isAutomatic && !isTouched -> base
        else -> base * page.patience
    }

    companion object {
        const val AUTOMATIC_FADE_MILLIS = 1_500
        const val FADE_MILLIS = 300

        /** Time the menu of a running scene waits for the next touch. */
        val MENU_TIME = 15.seconds
    }
}

/** What the buttons of the pages can trigger. */
interface FrameActions {
    fun open(page: FramePage)

    fun close()

    fun previousPhoto()

    fun nextPhoto()

    fun togglePlaying()

    fun setFavorite(photo: Photo, isFavorite: Boolean)

    fun hide(photo: Photo)

    fun selectFolder(folder: String?)

    fun openSettings()
}

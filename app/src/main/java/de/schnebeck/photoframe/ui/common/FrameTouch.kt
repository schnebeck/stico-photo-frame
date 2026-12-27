// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import java.time.LocalDate

/** What a tap on the information around the photo opens. */
interface FrameTouch {
    fun showOverview()

    fun showWeather()

    fun showDay(date: LocalDate)
}

private object NoTouch : FrameTouch {
    override fun showOverview() = Unit

    override fun showWeather() = Unit

    override fun showDay(date: LocalDate) = Unit
}

val LocalFrameTouch = staticCompositionLocalOf<FrameTouch> { NoTouch }

/** The whole area reacts to a tap; [label] tells screen readers what happens. */
fun Modifier.opens(label: String, action: () -> Unit): Modifier =
    clickable(onClickLabel = label, role = Role.Button, onClick = action)

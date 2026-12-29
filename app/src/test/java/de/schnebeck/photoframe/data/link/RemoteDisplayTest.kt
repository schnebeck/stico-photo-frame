// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.link.DisplayMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RemoteDisplayTest {
    private val display = RemoteDisplay()

    @Test
    fun `the clients learn what the display shows`() = runTest {
        assertEquals(DisplayMode.OFF, display.mode.first())
        display.onVisibleChanged(true)
        assertEquals(DisplayMode.ON, display.mode.first())
        display.onDarkChanged(true)
        assertEquals(DisplayMode.DARK, display.mode.first())
        display.onVisibleChanged(false)
        assertEquals(DisplayMode.OFF, display.mode.first())
    }
}

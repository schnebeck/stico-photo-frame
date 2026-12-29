// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.video

import androidx.compose.ui.Alignment
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.model.OverlayPlacement
import de.schnebeck.photoframe.domain.model.OverlayPosition
import de.schnebeck.photoframe.domain.model.OverlaySettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SoundCornerTest {
    private fun OverlaySettings.put(kind: OverlayKind, position: OverlayPosition, isOn: Boolean = true) =
        with(kind, OverlayPlacement(isOn, position))

    @Test
    fun `the symbol stands where no other information is`() {
        val usual = OverlaySettings()
        assertEquals(Alignment.BottomEnd, soundCorner(usual))
        val counted = usual.put(OverlayKind.COUNTER, OverlayPosition.BOTTOM_END)
        assertEquals(Alignment.CenterEnd, soundCorner(counted))
        val full = counted.put(OverlayKind.CLOCK, OverlayPosition.CENTER_END)
        assertEquals(Alignment.BottomEnd, soundCorner(full))
        assertEquals(Alignment.TopEnd, soundCorner(full.copy(weather = usual.weather.copy(enabled = false))))
    }
}

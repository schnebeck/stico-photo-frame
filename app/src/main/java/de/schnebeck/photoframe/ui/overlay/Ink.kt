// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import de.schnebeck.photoframe.ui.theme.FrameColors

/** Colours of texts and symbols for one kind of ground. */
@Immutable
class Ink(
    val text: Color,
    val muted: Color,
    val sunday: Color,
    val holidayPlate: Color,
    /** Frame around today. */
    val today: Color,
    /** Ground of today; transparent where the ground of the calendar is calm enough. */
    val todayPlate: Color,
    /** Thin line between two fields. */
    val rule: Color,
    /** Photos need a shadow behind the letters and a plate behind longer texts. */
    val isOnPhoto: Boolean,
) {
    companion object {
        private const val MUTED_ALPHA = 0.7f
        private const val RULE_ALPHA = 0.4f

        val OnPhoto = Ink(
            text = Color.White,
            muted = Color.White.copy(alpha = MUTED_ALPHA),
            sunday = FrameColors.Alert,
            holidayPlate = Color(0xB3401510),
            today = Color(0xFFFF5A48),
            todayPlate = Color(0xB3000000),
            rule = Color.White.copy(alpha = RULE_ALPHA),
            isOnPhoto = true,
        )
        val OnLightPaper = Ink(
            text = Color(0xFF2B2622),
            muted = Color(0xFF463E37),
            sunday = Color(0xFF861610),
            holidayPlate = Color(0xFFF3D7D0),
            today = Color(0xFFCF2217),
            todayPlate = Color.Transparent,
            rule = Color(0xFFD5CBB8),
            isOnPhoto = false,
        )
        val OnDarkPaper = Ink(
            text = FrameColors.Paper,
            muted = FrameColors.PaperDim,
            sunday = FrameColors.Alert,
            holidayPlate = FrameColors.AlertPanel,
            today = Color(0xFFFF5A48),
            todayPlate = Color.Transparent,
            rule = FrameColors.Outline,
            isOnPhoto = false,
        )

        /** Plate in the accent colour for the events of today. */
        val OnBrass = Ink(
            text = FrameColors.OnBrass,
            muted = FrameColors.OnBrass,
            sunday = FrameColors.OnBrass,
            holidayPlate = FrameColors.Brass,
            today = FrameColors.OnBrass,
            todayPlate = Color.Transparent,
            rule = FrameColors.OnBrass,
            isOnPhoto = false,
        )
    }
}

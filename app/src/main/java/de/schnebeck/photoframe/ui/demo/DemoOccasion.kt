// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.annotation.StringRes
import de.schnebeck.photoframe.R

/** Who watches the demo. The steps are the same; only some words depend on it. */
enum class DemoOccasion(
    @StringRes val startValue: Int,
    @StringRes val startHint: Int,
    /** Marks the value the shown settings already have. */
    @StringRes val chosen: Int,
    @StringRes val end: Int,
) {
    /** Started in the settings; it is based on the settings of this frame. */
    SETTINGS(R.string.demo_start_value, R.string.demo_start_hint, R.string.demo_chosen, R.string.demo_end),

    /** A frame without an account presents itself; it is based on the default settings. */
    SHOWCASE(
        R.string.demo_showcase_value, R.string.demo_showcase_hint,
        R.string.demo_showcase_chosen, R.string.demo_showcase_end,
    ),
}

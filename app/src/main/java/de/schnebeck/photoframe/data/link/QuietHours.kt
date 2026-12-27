// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.standby.StandbyPolicy
import java.time.LocalTime

/** Decides whether a client may light up the display. */
class QuietHours(
    private val display: RemoteDisplay,
    private val settings: SettingsRepository,
    private val time: () -> LocalTime = LocalTime::now,
) {
    /** A dark display stays dark at night, because somebody may be sleeping beside it. */
    suspend fun mustStayDark(): Boolean =
        !display.isAwake && StandbyPolicy.isNight(settings.currentSettings().standby, time())
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.standby.StandbyPolicy
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import java.time.LocalTime
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Brings photos and pages to the display. By day this also wakes a dark frame; at night it stays
 * dark, because somebody may be sleeping beside it.
 */
class ShowCommands(
    private val clients: ClientStore,
    private val photos: PhotoRepository,
    private val settings: SettingsRepository,
    private val display: RemoteDisplay,
    private val time: () -> LocalTime = LocalTime::now,
) {
    /** The photo may have been sent a moment ago, so the frame waits until it has fetched it. */
    suspend fun showOwnPhoto(client: ClientRecord, name: String): Reply {
        if (mustStayDark()) {
            return Reply(Outcome.ASLEEP)
        }
        val path = "${clients.current().photoFolder(client.id)}/$name"
        val photo = withTimeoutOrNull(ARRIVAL_TIME) {
            photos.photos.mapNotNull { list -> list.firstOrNull { it.id == path } }.first()
        }
        return if (photo == null) Reply(Outcome.NOT_FOUND) else show(photo)
    }

    suspend fun showPhoto(id: String): Reply {
        val photo = photos.photos.first().firstOrNull { it.file.name == id }
        return if (photo == null) Reply(Outcome.NOT_FOUND) else show(photo)
    }

    suspend fun showPage(command: FrameCommand.ShowPage): Reply = onDisplay { it.showPage(command.page) }

    private suspend fun show(photo: Photo): Reply = onDisplay {
        it.showPhoto(photo)
        true
    }

    private suspend fun onDisplay(action: suspend (DisplayTarget) -> Boolean): Reply {
        val isDark = mustStayDark()
        return withContext(Dispatchers.Main) {
            val target = display.target
            when {
                target == null -> Reply(Outcome.BUSY)
                isDark -> Reply(Outcome.ASLEEP)
                action(target) -> {
                    display.wake()
                    Reply(Outcome.DONE)
                }
                else -> Reply(Outcome.NOT_FOUND)
            }
        }
    }

    private suspend fun mustStayDark(): Boolean =
        !display.isAwake && StandbyPolicy.isNight(settings.currentSettings().standby, time())

    private companion object {
        val ARRIVAL_TIME = 45.seconds
    }
}

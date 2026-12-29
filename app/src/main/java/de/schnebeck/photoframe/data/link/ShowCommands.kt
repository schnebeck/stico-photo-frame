// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.notes.StoredNote
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Brings photos and pages to the display. By day this also wakes a dark frame. */
class ShowCommands(
    private val clients: ClientStore,
    private val photos: PhotoRepository,
    private val display: RemoteDisplay,
    private val quiet: QuietHours,
) {
    /** The photo may have been sent a moment ago, so the frame waits until it has fetched it. */
    suspend fun showOwnPhoto(client: ClientRecord, name: String): Reply {
        if (quiet.mustStayDark()) {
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

    /** The key holds the client, so nobody can call up the note of somebody else. */
    suspend fun showNote(client: ClientRecord, command: FrameCommand.ShowNote): Reply =
        onDisplay { it.showNote(StoredNote.keyOf(client.id, command.id)) }

    private suspend fun show(photo: Photo): Reply = onDisplay {
        it.showPhoto(photo)
        true
    }

    private suspend fun onDisplay(action: suspend (DisplayTarget) -> Boolean): Reply {
        val isDark = quiet.mustStayDark()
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

    private companion object {
        val ARRIVAL_TIME = 45.seconds
    }
}

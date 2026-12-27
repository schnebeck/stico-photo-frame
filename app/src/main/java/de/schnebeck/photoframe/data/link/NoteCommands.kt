// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.domain.notes.StoredNote
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.NoteText
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Takes in the notes of the clients. By day a note also lights up a dark frame. */
class NoteCommands(
    private val notes: NoteRepository,
    private val display: RemoteDisplay,
    private val quiet: QuietHours,
) {
    /** The note is safe as soon as it is stored; the display shows it when it is free. */
    suspend fun leave(client: ClientRecord, command: FrameCommand.LeaveNote, receivedAt: Instant): Reply {
        val text = NoteText.clean(command.text)
        if (text.isEmpty() || !LinkLayout.isId(command.id)) {
            return Reply(Outcome.FAILED)
        }
        if (!notes.add(StoredNote(command.id, client.id, text, receivedAt.epochSecond))) {
            return Reply(Outcome.FULL)
        }
        if (!quiet.mustStayDark()) {
            withContext(Dispatchers.Main) {
                display.target?.onNote()
                display.wake()
            }
        }
        return Reply(Outcome.DONE)
    }
}

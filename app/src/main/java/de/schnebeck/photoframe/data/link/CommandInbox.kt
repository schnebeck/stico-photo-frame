// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.data.net.PayloadTooLargeException
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DavItem
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

/** Reads the commands of a client, has them carried out and leaves the replies. */
class CommandInbox(private val handle: suspend (ClientRecord, FrameCommand, receivedAt: Instant) -> Reply) {
    /** Handles the waiting commands in their order. What is left over changes the folder and comes next time. */
    suspend fun empty(folder: DavFolder, client: ClientRecord) {
        val path = LinkLayout.clientFolder(client.id)
        val listing = folder.list("$path/${LinkLayout.COMMANDS}")
        for (item in listing.items.sortedBy { it.name }.take(MAX_AT_ONCE)) {
            val file = "$path/${LinkLayout.COMMANDS}/${item.name}"
            if (!item.isFolder && LinkLayout.isCommandFile(item.name)) {
                // Deleted first, so that a command that brings the app down does not come back
                val command = read(folder, file)
                folder.discard(file)
                val reply = command?.let { answer(client, it, item, listing.serverTime) } ?: Reply(Outcome.FAILED)
                folder.writeText("$path/${LinkLayout.REPLIES}/${item.name}", LinkJson.encode(Reply.serializer(), reply))
            } else {
                folder.discard(file)
            }
        }
        removeOldReplies(folder, "$path/${LinkLayout.REPLIES}")
    }

    private suspend fun read(folder: DavFolder, file: String): FrameCommand? = try {
        LinkJson.decode(FrameCommand.serializer(), folder.readText(file, LinkLayout.MAX_DOCUMENT_BYTES))
    } catch (_: PayloadTooLargeException) {
        null
    }

    private suspend fun answer(client: ClientRecord, command: FrameCommand, item: DavItem, now: Instant): Reply {
        val limit = command.validity
        if (limit != null && item.modified?.plus(limit.toJavaDuration())?.isBefore(now) == true) {
            return Reply(Outcome.EXPIRED)
        }
        return try {
            handle(client, command, item.modified ?: now)
        } catch (e: IOException) {
            Log.w(TAG, "A command has failed: ${e.javaClass.simpleName}")
            Reply(Outcome.FAILED)
        }
    }

    /** A client that has gone away does not fetch its replies, and one of them may be an invitation. */
    private suspend fun removeOldReplies(folder: DavFolder, path: String) {
        val listing = folder.list(path)
        listing.items
            .filter { it.modified?.plus(REPLY_LIFETIME)?.isBefore(listing.serverTime) != false }
            .forEach { folder.discard("$path/${it.name}") }
    }

    private companion object {
        const val TAG = "CommandInbox"
        const val MAX_AT_ONCE = 20
        val REPLY_LIFETIME = 10.minutes.toJavaDuration()
    }
}

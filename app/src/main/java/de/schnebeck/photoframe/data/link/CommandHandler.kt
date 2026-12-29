// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.config.ConfigValidator
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.domain.info.TextSanitizer
import de.schnebeck.photoframe.domain.model.VideoMode
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import de.schnebeck.photoframe.link.SettingsPatch
import java.time.Instant

/** Carries out the commands of the clients within the rights of their roles. */
class CommandHandler(
    private val clients: ClientStore,
    private val access: ClientAccess,
    private val settings: SettingsRepository,
    private val scheduler: WorkScheduler,
    private val shows: ShowCommands,
    private val photos: PhotoCommands,
    private val notes: NoteCommands,
) {
    /** [receivedAt] is the time at which the command has reached the cloud. */
    suspend fun handle(client: ClientRecord, command: FrameCommand, receivedAt: Instant): Reply {
        if (command.needsManager && client.role != ClientRole.MANAGER) {
            return Reply(Outcome.NOT_ALLOWED)
        }
        return when (command) {
            FrameCommand.Greet -> Reply(Outcome.DONE)
            is FrameCommand.ShowOwnPhoto -> shows.showOwnPhoto(client, command.name)
            is FrameCommand.ShowPhoto -> shows.showPhoto(command.id)
            is FrameCommand.ShowPage -> shows.showPage(command)
            is FrameCommand.ShowNote -> shows.showNote(client, command)
            is FrameCommand.LeaveNote -> notes.leave(client, command, receivedAt)
            is FrameCommand.ChangeSettings -> changeSettings(command)
            is FrameCommand.SetFavorites -> photos.setFavorites(command)
            is FrameCommand.SetHidden -> photos.setHidden(command)
            is FrameCommand.DeletePhotos -> photos.delete(command)
            is FrameCommand.RestorePhotos -> photos.restore(command)
            is FrameCommand.ListFolders -> listFolders(command.path)
            is FrameCommand.UseFolder -> useFolder(command)
            is FrameCommand.Invite -> invite(client, command.name)
        }
    }

    private suspend fun changeSettings(command: FrameCommand.ChangeSettings): Reply {
        val before = settings.currentSettings()
        settings.update { SettingsPatch.apply(command.changes, it) ?: it }
        val after = settings.currentSettings()
        if (after.syncIntervalMinutes != before.syncIntervalMinutes) {
            scheduler.schedule(after.syncIntervalMinutes)
        }
        val showed = before.slideshow.videos != VideoMode.OFF
        if ((after.slideshow.videos != VideoMode.OFF) != showed) {
            scheduler.syncNow()
        }
        if (after.interludes != before.interludes) {
            scheduler.refreshInfoNow()
        }
        val isUsable = SettingsPatch.apply(command.changes, after) != null
        return Reply(if (isUsable) Outcome.DONE else Outcome.FAILED)
    }

    private suspend fun listFolders(path: String): Reply {
        val folder = ConfigValidator.normalizeFolder(path) ?: return Reply(Outcome.FAILED)
        val names = access.accountFolder().list(folder).items
            .filter { it.isFolder && !it.name.startsWith(HIDDEN_PREFIX) }
            .map { it.name }
            .filter { folder != "/" || it != LinkLayout.ROOT }
        return Reply(Outcome.DONE, folders = names.sortedWith(String.CASE_INSENSITIVE_ORDER))
    }

    /** The slideshow keeps at least one folder of the account. */
    private suspend fun useFolder(command: FrameCommand.UseFolder): Reply {
        val folder = ConfigValidator.normalizeFolder(command.path)
        if (folder == null || "$folder/".startsWith("/${LinkLayout.ROOT}/")) {
            return Reply(Outcome.NOT_ALLOWED)
        }
        var isDone = true
        settings.updateSources { sources ->
            val folders = if (command.isUsed) (sources.folders + folder).distinct() else sources.folders - folder
            isDone = folders.isNotEmpty() && folders.size <= MAX_FOLDERS
            if (isDone) {
                val isDeep = command.withSubfolders ?: (folder in sources.deepFolders)
                sources.choosing(folders).reaching(folder, isDeep)
            } else {
                sources
            }
        }
        if (isDone) {
            scheduler.syncNow()
        }
        return Reply(if (isDone) Outcome.DONE else Outcome.NOT_ALLOWED)
    }

    /** Managers are appointed on the frame only, so a stolen phone cannot create further ones. */
    private suspend fun invite(client: ClientRecord, rawName: String): Reply {
        val name = TextSanitizer.singleLine(rawName, ClientRecord.MAX_NAME_LENGTH)
        if (name.isEmpty() || clients.current().active.size >= MAX_CLIENTS) {
            return Reply(Outcome.NOT_ALLOWED)
        }
        val invitation = access.invite(name, ClientRole.PARTICIPANT, invitedBy = client.id)
        return Reply(Outcome.DONE, invitation = invitation.encode())
    }

    private companion object {
        const val MAX_FOLDERS = 50
        const val MAX_CLIENTS = 50
        const val HIDDEN_PREFIX = "."
    }
}

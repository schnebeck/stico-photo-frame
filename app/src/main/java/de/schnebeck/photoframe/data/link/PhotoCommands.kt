// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import kotlinx.coroutines.flow.first

/** Commands of the managers about the photos: favourites, hidden photos and the trash bin. */
class PhotoCommands(
    private val photos: PhotoRepository,
    private val marks: PhotoMarkStore,
    private val bin: PhotoBin,
    private val scheduler: WorkScheduler,
) {
    suspend fun setFavorites(command: FrameCommand.SetFavorites): Reply = withPhotos(command.ids) { chosen ->
        marks.setFavorites(chosen.placesOf(), command.isFavorite)
    }

    suspend fun setHidden(command: FrameCommand.SetHidden): Reply = withPhotos(command.ids) { chosen ->
        marks.setHidden(chosen.placesOf(), command.isHidden)
    }

    suspend fun delete(command: FrameCommand.DeletePhotos): Reply = withPhotos(command.ids) { bin.delete(it) }

    suspend fun restore(command: FrameCommand.RestorePhotos): Reply {
        if (command.ids.size > LinkLayout.MAX_PHOTOS_AT_ONCE) {
            return Reply(Outcome.NOT_ALLOWED)
        }
        val restored = bin.restore(command.ids)
        if (restored.isEmpty()) {
            return Reply(Outcome.NOT_FOUND)
        }
        // Whoever brings a photo back wants to see it
        marks.setHidden(restored.toSet(), isHidden = false)
        scheduler.syncNow()
        return Reply(Outcome.DONE)
    }

    private suspend fun withPhotos(ids: Set<String>, action: suspend (List<Photo>) -> Unit): Reply {
        if (ids.size > LinkLayout.MAX_PHOTOS_AT_ONCE) {
            return Reply(Outcome.NOT_ALLOWED)
        }
        val chosen = photos.stored.first().filter { it.file.name in ids }
        if (chosen.isEmpty()) {
            return Reply(Outcome.NOT_FOUND)
        }
        action(chosen)
        return Reply(Outcome.DONE)
    }

    private fun List<Photo>.placesOf(): Set<String> = map { it.id }.toSet()
}

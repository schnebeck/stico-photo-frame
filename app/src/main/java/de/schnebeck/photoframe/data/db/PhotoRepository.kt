// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.db

import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.settings.PhotoMarks
import de.schnebeck.photoframe.domain.image.ImageStats
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.domain.model.VideoClip
import java.time.LocalDateTime
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transform

/** Pictures in the local cache, oldest first. */
class PhotoRepository(private val dao: PhotoDao, private val files: PhotoFiles, marks: PhotoMarkStore) {
    /** Everything on the device, hidden photos included. */
    val stored: Flow<List<Photo>> = dao.observeShowable()
        .transform { entities ->
            emit(entities)
            // During a sync, every photo changes the list, and reading a long one takes its time
            delay(PAUSE)
        }
        .combine(marks.marks) { entities, marks -> entities.mapNotNull { toPhoto(it, marks) } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    /** The photos of the slideshow. */
    val photos: Flow<List<Photo>> = stored.map { list -> list.filter { !it.isHidden } }

    /** To be called for a photo that has been deleted in the cloud, so that it disappears at once. */
    suspend fun forget(id: String) = dao.delete(listOf(id))

    private fun toPhoto(entity: PhotoEntity, marks: PhotoMarks): Photo? {
        val name = entity.fileName ?: return null
        return Photo(
            id = entity.remotePath,
            folder = entity.folder,
            file = files.file(name),
            caption = entity.caption,
            takenAt = entity.takenAt?.let(LocalDateTime::parse),
            orientation = PhotoOrientation.of(entity.width, entity.height),
            stats = statsOf(entity),
            isFavorite = entity.remotePath in marks.favorites,
            isHidden = entity.remotePath in marks.hidden,
            video = videoOf(entity),
        )
    }

    private fun videoOf(entity: PhotoEntity): VideoClip? {
        val name = entity.videoName ?: return null
        val millis = entity.videoMillis ?: return null
        return VideoClip(files.file(name), millis.milliseconds, entity.hasSound)
    }

    private fun statsOf(entity: PhotoEntity): ImageStats? {
        val low = entity.lumaLow ?: return null
        val high = entity.lumaHigh ?: return null
        val saturation = entity.saturation ?: return null
        return ImageStats(low, high, saturation)
    }

    private companion object {
        val PAUSE = 2.seconds
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.domain.info.TextSanitizer
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Requests to Lorem Picsum, a free service with photos of the collection Unsplash. */
object PicsumApi {
    private const val ENDPOINT = "https://picsum.photos"
    private const val COLLECTION = "Unsplash"

    /** Length of the list of photos. */
    private const val PHOTO_COUNT = 993L

    /**
     * Neighbours in the list often belong to one series, so each day goes on by this step. It has no
     * common divisor with [PHOTO_COUNT]: every photo has its turn before the first one returns.
     */
    private const val DAILY_STEP = 389L

    /** Enough for the displays of tablets. */
    private const val LONG_EDGE = 1920
    private const val MAX_NAME_LENGTH = 60
    private val json = Json { ignoreUnknownKeys = true }

    /** One entry of the list, the same for the whole day. */
    fun entryUrl(date: LocalDate): String {
        val page = Math.floorMod(date.toEpochDay() * DAILY_STEP, PHOTO_COUNT) + 1
        return "$ENDPOINT/v2/list?page=$page&limit=1"
    }

    fun photo(answer: String): RemotePicture {
        val entry = decode(answer).firstOrNull() ?: throw MalformedResponseException("No picture of the day")
        val id = entry.id.toLongOrNull()
        if (id == null || id < 0 || entry.width <= 0 || entry.height <= 0) {
            throw MalformedResponseException("Unexpected entry of the picture")
        }
        val photographer = TextSanitizer.singleLine(entry.author, MAX_NAME_LENGTH)
        return RemotePicture(
            name = "picsum-$id",
            address = "$ENDPOINT/id/$id/${sizeOf(entry)}.jpg",
            title = null,
            credits = listOf(photographer, COLLECTION).filter { it.isNotEmpty() },
        )
    }

    /** The whole photo in its own format, reduced to the size of a display. */
    private fun sizeOf(entry: Entry): String {
        val scale = minOf(1.0, LONG_EDGE.toDouble() / maxOf(entry.width, entry.height))
        val width = (entry.width * scale).toInt().coerceAtLeast(1)
        val height = (entry.height * scale).toInt().coerceAtLeast(1)
        return "$width/$height"
    }

    private fun decode(answer: String): List<Entry> = try {
        json.decodeFromString<List<Entry>>(answer)
    } catch (e: SerializationException) {
        throw MalformedResponseException("Unexpected answer of Lorem Picsum: ${e.message}")
    }

    @Serializable
    private data class Entry(val id: String, val author: String = "", val width: Int, val height: Int)
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import android.util.Log
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.DayPicture
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Picture of a service, before it is loaded. */
data class RemotePicture(
    /** Unique among all services and usable as a part of a file name. */
    val name: String,
    val address: String,
    val title: String?,
    val credits: List<String>,
)

/**
 * Background picture of the day of Bing, or a photo of Unsplash if Bing has none. It lies in
 * [directory] under a name that belongs to its description.
 */
class PictureService(private val directory: File, private val fetcher: SourceFetcher) {
    /** Loads picture and description; returns what [parse] needs to show them. */
    suspend fun load(date: LocalDate, language: String): String = try {
        store(BingApi.photo(fetcher.fetchText(BingApi.entryUrl(language), credentials = null)))
    } catch (e: IOException) {
        Log.w(TAG, "No picture of Bing: ${e.message}")
        store(PicsumApi.photo(fetcher.fetchText(PicsumApi.entryUrl(date), credentials = null)))
    }

    private suspend fun store(picture: RemotePicture): String {
        val target = fileOf(picture.name)
        if (!target.exists()) {
            val partial = File(directory, PARTIAL_NAME)
            fetcher.fetchFile(picture.address, partial)
            if (!partial.renameTo(target)) {
                throw MalformedResponseException("Picture could not be stored")
            }
        }
        directory.listFiles { file -> isPicture(file) && file != target }?.forEach { it.delete() }
        return Json.encodeToString(StoredPicture(picture.name, picture.title, picture.credits))
    }

    /** Null if the picture itself is missing. */
    fun parse(text: String): DayPicture? {
        val stored = try {
            Json.decodeFromString<StoredPicture>(text)
        } catch (e: SerializationException) {
            throw MalformedResponseException("Unexpected stored picture: ${e.message}")
        }
        val file = fileOf(stored.name)
        if (!file.exists()) {
            return null
        }
        return DayPicture(file, stored.title, stored.credits)
    }

    fun clear() {
        directory.listFiles { file -> isPicture(file) }?.forEach { it.delete() }
    }

    private fun isPicture(file: File) = file.name.startsWith(NAME_START) && file.name.endsWith(NAME_END)

    private fun fileOf(name: String) = File(directory, "$NAME_START$name$NAME_END")

    @Serializable
    private data class StoredPicture(val name: String, val title: String? = null, val credits: List<String>)

    private companion object {
        const val TAG = "PictureService"
        const val NAME_START = "picture-"
        const val NAME_END = ".image"
        const val PARTIAL_NAME = "picture.part"
    }
}

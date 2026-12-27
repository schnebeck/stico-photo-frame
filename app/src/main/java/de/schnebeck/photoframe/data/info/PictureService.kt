// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.domain.info.DayPicture
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Picture of the day of Wikimedia Commons, a collection of works under free licences. The picture
 * lies in [directory] under a name that belongs to its description.
 */
class PictureService(private val directory: File, private val fetcher: SourceFetcher) {
    /** Loads picture and description; returns what [parse] needs to show them. */
    suspend fun load(date: LocalDate, language: String): String {
        val picture = CommonsApi.picture(fetcher.fetchText(CommonsApi.pictureUrl(date), credentials = null))
        val target = fileOf(picture.id)
        if (!target.exists()) {
            val partial = File(directory, PARTIAL_NAME)
            fetcher.fetchFile(checked(picture.address), partial)
            if (!partial.renameTo(target)) {
                throw MalformedResponseException("Picture could not be stored")
            }
        }
        directory.listFiles { file -> isPicture(file) && file != target }?.forEach { it.delete() }
        val title = description(date, language)
        return Json.encodeToString(StoredPicture(picture.id, title, picture.artist, picture.license))
    }

    /** Null if the picture itself is missing. */
    fun parse(text: String): DayPicture? {
        val stored = try {
            Json.decodeFromString<StoredPicture>(text)
        } catch (e: SerializationException) {
            throw MalformedResponseException("Unexpected stored picture: ${e.message}")
        }
        val file = fileOf(stored.id)
        if (!file.exists()) {
            return null
        }
        return DayPicture(file, stored.title, listOfNotNull(stored.artist, stored.license, COLLECTION))
    }

    fun clear() {
        directory.listFiles { file -> isPicture(file) }?.forEach { it.delete() }
    }

    /** The picture is worth showing without a description, too. */
    private suspend fun description(date: LocalDate, language: String): String? = try {
        CommonsApi.description(fetcher.fetchText(CommonsApi.descriptionUrl(date, language), credentials = null))
    } catch (_: IOException) {
        null
    }

    private fun isPicture(file: File) = file.name.startsWith(NAME_START) && file.name.endsWith(NAME_END)

    private fun fileOf(id: Long) = File(directory, "$NAME_START$id$NAME_END")

    /** Only pictures of Wikimedia itself are loaded, whatever the answer says. */
    private fun checked(address: String): String {
        val url = address.toHttpUrlOrNull()
        if (url == null || !url.isHttps || !url.host.endsWith(PICTURE_HOST)) {
            throw MalformedResponseException("Unexpected address of the picture")
        }
        return url.toString()
    }

    @Serializable
    private data class StoredPicture(
        val id: Long,
        val title: String? = null,
        val artist: String? = null,
        val license: String? = null,
    )

    private companion object {
        const val COLLECTION = "Wikimedia Commons"
        const val PICTURE_HOST = ".wikimedia.org"
        const val NAME_START = "picture-"
        const val NAME_END = ".image"
        const val PARTIAL_NAME = "picture.part"
    }
}

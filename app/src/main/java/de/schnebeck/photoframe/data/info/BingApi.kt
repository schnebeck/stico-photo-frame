// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.domain.info.TextSanitizer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Requests for the background picture of the day of Bing, which goes with the season and with holidays. */
object BingApi {
    private const val ENDPOINT = "https://www.bing.com"
    private const val COLLECTION = "Microsoft Bing"
    private const val GERMAN = "de"
    private const val MAX_TITLE_LENGTH = 180
    private const val MAX_CREDIT_LENGTH = 60

    /** Enough for the displays of tablets. */
    private const val SIZE = "1920x1080"

    /** Only pictures of the service itself are loaded, whatever the answer says. */
    private val picturePath = Regex("/th\\?id=OHR\\.([A-Za-z0-9_-]{1,120})")

    /** What the picture shows, and in brackets behind it whose it is. */
    private val description = Regex("(.*?)\\s*\\(\u00A9\\s*([^()]*)\\)\\s*")
    private val json = Json { ignoreUnknownKeys = true }

    fun entryUrl(language: String): String {
        val market = if (language == GERMAN) "de-DE" else "en-US"
        return "$ENDPOINT/HPImageArchive.aspx?format=js&idx=0&n=1&mkt=$market"
    }

    fun photo(answer: String): RemotePicture {
        val entry = decode(answer).images.firstOrNull() ?: throw MalformedResponseException("No picture of the day")
        if (!entry.isBackground) {
            throw MalformedResponseException("Picture is not free for use as a background")
        }
        val name = picturePath.matchEntire(entry.path)?.groupValues?.get(1)
            ?: throw MalformedResponseException("Unexpected address of the picture")
        val parts = description.matchEntire(entry.description)?.groupValues
        val title = TextSanitizer.singleLine(parts?.get(1) ?: entry.description, MAX_TITLE_LENGTH)
        val owner = TextSanitizer.singleLine(parts?.get(2).orEmpty(), MAX_CREDIT_LENGTH)
        return RemotePicture(
            name = "bing-$name",
            address = "$ENDPOINT/th?id=OHR.${name}_$SIZE.jpg",
            title = title.ifEmpty { null },
            credits = listOf(owner, COLLECTION).filter { it.isNotEmpty() },
        )
    }

    private fun decode(answer: String): Answer = try {
        json.decodeFromString<Answer>(answer)
    } catch (e: SerializationException) {
        throw MalformedResponseException("Unexpected answer of Bing: ${e.message}")
    }

    @Serializable
    private data class Answer(val images: List<Entry> = emptyList())

    @Serializable
    private data class Entry(
        @SerialName("urlbase") val path: String,
        @SerialName("copyright") val description: String = "",
        /** Whether the owner allows the use as a background picture. */
        @SerialName("wp") val isBackground: Boolean = false,
    )
}

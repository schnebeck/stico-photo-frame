// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import java.time.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

/** Requests to Wikimedia Commons for the picture of the day, and what the answers say. */
object CommonsApi {
    private const val ENDPOINT = "https://commons.wikimedia.org/w/api.php"

    /** One of the widths Wikimedia keeps ready; enough for the displays of tablets. */
    private const val PICTURE_WIDTH = 1920
    private const val MAX_DESCRIPTION_LENGTH = 180
    private const val MAX_CREDIT_LENGTH = 60
    private val json = Json { ignoreUnknownKeys = true }

    /** A picture with artist and licence as plain text. */
    data class Picture(val id: Long, val address: String, val artist: String?, val license: String?)

    fun pictureUrl(date: LocalDate): String = request("query")
        .addQueryParameter("generator", "images")
        .addQueryParameter("titles", "Template:Potd/$date")
        .addQueryParameter("prop", "imageinfo")
        .addQueryParameter("iiprop", "url|mime|extmetadata")
        .addQueryParameter("iiurlwidth", PICTURE_WIDTH.toString())
        .addQueryParameter("iiextmetadatafilter", "Artist|LicenseShortName")
        .build()
        .toString()

    /**
     * Commons keeps a description of the day for each language on a page of its own. The description
     * in the data of the file is no substitute: it silently falls back to English.
     */
    fun descriptionUrl(date: LocalDate, language: String): String {
        val page = "Potd/$date ($language)"
        return request("parse")
            .addQueryParameter("contentmodel", "wikitext")
            .addQueryParameter("prop", "text")
            .addQueryParameter("disablelimitreport", "1")
            .addQueryParameter("wrapoutputclass", "")
            .addQueryParameter("text", "{{#ifexist:Template:$page|{{$page}}}}")
            .build()
            .toString()
    }

    fun picture(answer: String): Picture {
        val pages = decode<PictureAnswer>(answer).query?.pages.orEmpty()
        val page = pages.firstOrNull { it.images.firstOrNull()?.isPicture == true }
            ?: throw MalformedResponseException("No picture of the day")
        val image = page.images.first()
        return Picture(
            id = page.id,
            address = image.address,
            artist = image.about.artist?.value.plain(MAX_CREDIT_LENGTH),
            license = image.about.license?.value.plain(MAX_CREDIT_LENGTH),
        )
    }

    /** Null if there is no description in the wanted language. */
    fun description(answer: String): String? =
        decode<DescriptionAnswer>(answer).parse?.text.plain(MAX_DESCRIPTION_LENGTH)

    private fun request(action: String): HttpUrl.Builder = ENDPOINT.toHttpUrl().newBuilder()
        .addQueryParameter("action", action)
        .addQueryParameter("format", "json")
        .addQueryParameter("formatversion", "2")

    private inline fun <reified T> decode(text: String): T = try {
        json.decodeFromString<T>(text)
    } catch (e: SerializationException) {
        throw MalformedResponseException("Unexpected answer of Wikimedia Commons: ${e.message}")
    }

    private fun String?.plain(maxLength: Int): String? =
        this?.let { HtmlText.plain(it, maxLength) }?.takeIf { it.isNotEmpty() }

    @Serializable
    private data class PictureAnswer(val query: Query? = null)

    @Serializable
    private data class Query(val pages: List<Page> = emptyList())

    @Serializable
    private data class Page(
        @SerialName("pageid") val id: Long,
        @SerialName("imageinfo") val images: List<Image> = emptyList(),
    )

    @Serializable
    private data class Image(
        @SerialName("thumburl") val address: String = "",
        val mime: String = "",
        @SerialName("extmetadata") val about: About = About(),
    ) {
        val isPicture: Boolean
            get() = mime.startsWith("image/")
    }

    @Serializable
    private data class About(
        @SerialName("Artist") val artist: Field? = null,
        @SerialName("LicenseShortName") val license: Field? = null,
    )

    @Serializable
    private data class Field(val value: String = "")

    @Serializable
    private data class DescriptionAnswer(val parse: Rendered? = null)

    @Serializable
    private data class Rendered(val text: String = "")
}

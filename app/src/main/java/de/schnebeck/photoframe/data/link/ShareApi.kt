// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.readTextBounded
import de.schnebeck.photoframe.domain.model.FrameCredentials
import java.io.IOException
import java.net.HttpURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** The Nextcloud does not create the link, for instance because its administrator forbids it. */
class ShareRefusedException : IOException("The server refuses the link")

@Serializable
data class Share(val id: String, val token: String)

/** Creates and deletes public links to folders of the account. */
class ShareApi(private val http: OkHttpClient) {
    /** Link to the folder [path], either only to read or also to add, change and delete files in it. */
    suspend fun create(
        credentials: FrameCredentials,
        path: String,
        password: String,
        label: String,
        isWritable: Boolean,
    ): Share {
        val form = FormBody.Builder()
            .add("path", path)
            .add("shareType", PUBLIC_LINK)
            .add("permissions", if (isWritable) READ_AND_WRITE else READ_ONLY)
            .add("password", password)
            .add("label", label)
            .build()
        val (code, text) = call(credentials, "") { post(form) }
        if (code in REFUSALS) {
            throw ShareRefusedException()
        }
        requireSuccess(code)
        return try {
            json.decodeFromString(Answer.serializer(), text).ocs.data
        } catch (_: SerializationException) {
            throw MalformedResponseException("Unexpected answer to a new link")
        }
    }

    /** A link that is already gone is fine. */
    suspend fun delete(credentials: FrameCredentials, id: String) {
        val (code, _) = call(credentials, id) { delete() }
        if (code != HttpURLConnection.HTTP_NOT_FOUND) {
            requireSuccess(code)
        }
    }

    private suspend fun call(
        credentials: FrameCredentials,
        id: String,
        method: Request.Builder.() -> Request.Builder,
    ): Pair<Int, String> {
        val url = credentials.serverUrl.toHttpUrl().newBuilder().addPathSegments(ENDPOINT)
        if (id.isNotEmpty()) {
            url.addPathSegment(id)
        }
        val request = Request.Builder()
            .url(url.build())
            .header("Authorization", Credentials.basic(credentials.user, credentials.appPassword, Charsets.UTF_8))
            .header("OCS-APIRequest", "true")
            .header("Accept", "application/json")
            .method()
            .build()
        return runInterruptible(Dispatchers.IO) {
            http.newCall(request).execute().use { it.code to it.body.readTextBounded(MAX_ANSWER_BYTES) }
        }
    }

    private fun requireSuccess(code: Int) {
        if (code != HttpURLConnection.HTTP_OK) {
            throw HttpStatusException(code)
        }
    }

    @Serializable
    private data class Answer(val ocs: Content)

    @Serializable
    private data class Content(val data: Share)

    private companion object {
        const val ENDPOINT = "ocs/v2.php/apps/files_sharing/api/v1/shares"
        const val PUBLIC_LINK = "3"

        const val READ_ONLY = "1"

        /** Sum of read 1, update 2, create 4 and delete 8. */
        const val READ_AND_WRITE = "15"
        const val MAX_ANSWER_BYTES = 256L * 1024L
        val REFUSALS = setOf(HttpURLConnection.HTTP_BAD_REQUEST, HttpURLConnection.HTTP_FORBIDDEN)
        val json = Json { ignoreUnknownKeys = true }
    }
}

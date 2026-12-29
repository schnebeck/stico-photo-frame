// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6
package de.schnebeck.photoframe.data.webdav

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.net.readTextBounded
import de.schnebeck.photoframe.data.net.requireSuccess
import de.schnebeck.photoframe.domain.model.FrameCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** Exchanges the password of a one-time code for an app password that lasts. */
class OneTimeLogin(private val http: OkHttpClient) {
    suspend fun exchange(credentials: FrameCredentials): FrameCredentials {
        val login = Credentials.basic(credentials.user, credentials.appPassword, Charsets.UTF_8)
        val request = Request.Builder()
            .url(credentials.serverUrl.toHttpUrl().newBuilder().addPathSegments(ENDPOINT).build())
            .header("Authorization", login)
            .header("OCS-APIRequest", "true")
            .header("Accept", "application/json")
            .build()
        val text = runInterruptible(Dispatchers.IO) {
            http.newCall(request).execute().use { it.requireSuccess().body.readTextBounded(MAX_ANSWER_BYTES) }
        }
        return credentials.copy(appPassword = read(text))
    }

    private fun read(text: String): String = try {
        json.decodeFromString(Answer.serializer(), text).ocs.data.password
    } catch (_: SerializationException) {
        throw MalformedResponseException("Unexpected answer to a one-time login")
    }

    @Serializable
    private data class Answer(val ocs: Content)

    @Serializable
    private data class Content(val data: Lasting)

    @Serializable
    private data class Lasting(@SerialName("apppassword") val password: String)

    private companion object {
        const val ENDPOINT = "ocs/v2.php/core/getapppassword-onetime"
        const val MAX_ANSWER_BYTES = 64L * 1024L
        val json = Json { ignoreUnknownKeys = true }
    }
}

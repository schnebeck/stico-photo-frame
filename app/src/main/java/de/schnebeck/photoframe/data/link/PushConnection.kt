// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.net.readTextBounded
import de.schnebeck.photoframe.data.net.requireSuccess
import de.schnebeck.photoframe.domain.model.FrameCredentials
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** What the push service says. */
enum class PushEvent { LOGIN, CHANGE }

/** Open connection on which a Nextcloud with the app "Client Push" reports every changed file. */
class PushConnection(private val http: OkHttpClient) {
    private val socketHttp by lazy { http.newBuilder().pingInterval(PING_SECONDS, TimeUnit.SECONDS).build() }

    /** Address of the push service, null if the server does not offer one. */
    suspend fun endpoint(credentials: FrameCredentials): HttpUrl? {
        val server = credentials.serverUrl.toHttpUrl()
        val request = Request.Builder()
            .url(server.newBuilder().addPathSegments(CAPABILITIES).build())
            .header("Authorization", Credentials.basic(credentials.user, credentials.appPassword, Charsets.UTF_8))
            .header("OCS-APIRequest", "true")
            .header("Accept", "application/json")
            .build()
        val text = runInterruptible(Dispatchers.IO) {
            http.newCall(request).execute().use { it.requireSuccess().body.readTextBounded(MAX_ANSWER_BYTES) }
        }
        val address = find(text)?.replaceFirst("ws", "http")?.toHttpUrlOrNull()
        // The password only goes to the server it belongs to, and never in the clear
        return address?.takeIf { it.host == server.host && it.isHttps == server.isHttps }
    }

    /** The login and then each change; fails when the connection breaks. */
    fun events(credentials: FrameCredentials, endpoint: HttpUrl): Flow<PushEvent> = callbackFlow {
        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(credentials.user)
                webSocket.send(credentials.appPassword)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                when {
                    text == LOGGED_IN -> trySendBlocking(PushEvent.LOGIN)
                    text.startsWith(FILE_CHANGED) -> trySendBlocking(PushEvent.CHANGE)
                    text.startsWith(REFUSED) -> close(IOException("The push service refuses the login"))
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                close(IOException("The push service ends the connection"))
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(t as? IOException ?: IOException(t))
            }
        }
        val socket = socketHttp.newWebSocket(Request.Builder().url(endpoint).build(), listener)
        awaitClose { socket.cancel() }
    }

    private fun find(answer: String): String? = try {
        val path = listOf("ocs", "data", "capabilities", "notify_push", "endpoints", "websocket")
        val found = path.fold<String, JsonElement?>(Json.parseToJsonElement(answer)) { element, name ->
            (element as? JsonObject)?.get(name)
        }
        (found as? JsonPrimitive)?.content
    } catch (_: SerializationException) {
        null
    }

    private companion object {
        const val CAPABILITIES = "ocs/v2.php/cloud/capabilities"
        const val MAX_ANSWER_BYTES = 1024L * 1024L

        /** Keeps routers on the way from closing an idle connection. */
        const val PING_SECONDS = 45L
        const val LOGGED_IN = "authenticated"
        const val FILE_CHANGED = "notify_file"
        const val REFUSED = "err"
    }
}

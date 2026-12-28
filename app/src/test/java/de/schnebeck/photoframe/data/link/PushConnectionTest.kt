// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.domain.model.FrameCredentials
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PushConnectionTest {
    private val server = MockWebServer()
    private val connection = PushConnection(OkHttpClient())
    private val received = CopyOnWriteArrayList<String>()
    private val credentials by lazy { FrameCredentials(server.url("/").toString().trimEnd('/'), "frame", "secret") }

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun offer(address: String) {
        val body = """{"ocs":{"data":{"capabilities":{"notify_push":{"endpoints":{"websocket":"$address"}}}}}}"""
        server.enqueue(MockResponse.Builder().body(body).build())
    }

    /** Answers the login with [answers]. */
    private fun serve(vararg answers: String) {
        val listener = object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                received += text
                if (received.size == 2) {
                    answers.forEach(webSocket::send)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }
        }
        server.enqueue(MockResponse.Builder().webSocketUpgrade(listener).build())
    }

    @Test
    fun `changes arrive after the login`() = runBlocking {
        offer("ws://${server.hostName}:${server.port}/push/ws")
        serve("authenticated", "notify_activity", "notify_file")
        val endpoint = checkNotNull(connection.endpoint(credentials))
        assertEquals("/push/ws", endpoint.encodedPath)
        val events = connection.events(credentials, endpoint).take(2).toList()
        assertEquals(listOf(PushEvent.LOGIN, PushEvent.CHANGE), events)
        assertEquals(listOf("frame", "secret"), received.toList())
    }

    @Test
    fun `a refused login is a failure`() {
        serve("err: Invalid credentials")
        assertThrows(IOException::class.java) {
            runBlocking { connection.events(credentials, server.url("/push/ws")).toList() }
        }
    }

    @Test
    fun `other servers do not get the password`() = runBlocking {
        offer("ws://push.example.com/ws")
        assertNull(connection.endpoint(credentials))
        server.enqueue(MockResponse.Builder().body("""{"ocs":{"data":{"capabilities":{}}}}""").build())
        assertNull(connection.endpoint(credentials))
    }
}

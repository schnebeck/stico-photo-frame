// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.schnebeck.photoframe.data.webdav.PropfindParser
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.link.ClientRole
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.kxml2.io.KXmlParser

class ClientAccessTest {
    @TempDir
    lateinit var directory: File
    private val server = MockWebServer()
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val calls = mutableListOf<String>()
    private var shareCode = 200
    private var deletionCode = 200
    private lateinit var store: ClientStore
    private lateinit var access: ClientAccess

    @BeforeEach
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath
                synchronized(calls) { calls += "${request.method} $path" }
                val isShare = "files_sharing" in path
                val code = when {
                    isShare && request.method == "POST" -> shareCode
                    isShare -> deletionCode
                    else -> 201
                }
                val body = """{"ocs":{"meta":{"statuscode":200},"data":{"id":"7","token":"aB3dE5fG7hJ9kLm","x":1}}}"""
                return MockResponse.Builder().code(code).body(if (isShare) body else "").build()
            }
        }
        server.start()
        store = ClientStore(PreferenceDataStoreFactory.create(scope = scope) { File(directory, "t.preferences_pb") })
        val http = OkHttpClient()
        val account = FrameCredentials(server.url("/").toString().trimEnd('/'), "frame", "secret")
        access = ClientAccess(http, PropfindParser { KXmlParser() }, ShareApi(http), store) { account }
    }

    @AfterEach
    fun stop() {
        server.close()
        scope.cancel()
    }

    @Test
    fun `an invitation creates the folders before the link`() = runTest {
        val invitation = access.invite("Anna", ClientRole.PARTICIPANT)
        assertEquals("aB3dE5fG7hJ9kLm", invitation.token)
        val client = store.current().active.single()
        assertEquals("Anna" to "7", client.name to client.shareId)
        val frameId = store.current().frameId
        assertTrue(calls.first().endsWith("/files/frame/Stico-Photoframe"))
        val folder = "/remote.php/dav/files/frame/Stico-Photoframe/$frameId/clients/${client.id}"
        assertTrue(calls.contains("PUT $folder/state.json"))
        assertTrue(calls.last().startsWith("POST /ocs/"))
        assertFalse(invitation.password in client.toString())
    }

    @Test
    fun `a refused link leaves no client behind`() = runTest {
        shareCode = 403
        val problem = runCatching { access.invite("Anna", ClientRole.PARTICIPANT) }.exceptionOrNull()
        assertTrue(problem is ShareRefusedException)
        assertTrue(store.current().clients.isEmpty())
    }

    @Test
    fun `an excluded client loses its link and its photos can stay`() = runTest {
        access.invite("Anna", ClientRole.PARTICIPANT)
        access.invite("Paul", ClientRole.MANAGER)
        val (anna, paul) = store.current().clients
        access.exclude(setOf(anna.id), dropsPhotos = false)
        assertEquals(ClientStatus.EXCLUDED, store.current().client(anna.id)?.status)
        access.exclude(setOf(paul.id), dropsPhotos = true)
        assertEquals(listOf(anna.id), store.current().clients.map { it.id })
        assertTrue(calls.contains("DELETE /ocs/v2.php/apps/files_sharing/api/v1/shares/7"))
        assertTrue(calls.last().endsWith("/clients/${paul.id}"))
        assertTrue(store.current().active.isEmpty())
    }

    @Test
    fun `without the server a client is ignored at once and loses its link later`() = runTest {
        access.invite("Anna", ClientRole.PARTICIPANT)
        deletionCode = 503
        val everybody = store.current().active.map { it.id }.toSet()
        val problem = runCatching { access.exclude(everybody, true) }.exceptionOrNull()
        assertTrue(problem is IOException)
        assertTrue(store.current().active.isEmpty())
        assertEquals(ClientStatus.EXCLUDING, store.current().clients.single().status)
        deletionCode = 404
        access.finishExclusions()
        assertTrue(store.current().clients.isEmpty())
    }
}

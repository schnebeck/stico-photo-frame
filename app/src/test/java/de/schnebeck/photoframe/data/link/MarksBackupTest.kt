// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.settings.PhotoMarks
import de.schnebeck.photoframe.data.webdav.PropfindParser
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.link.LinkJson
import java.io.File
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.kxml2.io.KXmlParser

private const val ROOT = "/remote.php/dav/files/frame/Stico-Photoframe"
private const val OLD = "0123456789abcdef"
private const val OLDER = "fedcba9876543210"

class MarksBackupTest {
    @TempDir
    lateinit var directory: File
    private val server = MockWebServer()
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    /** The cloud: texts of the files by their paths. */
    private val files = mutableMapOf<String, String>()
    private var isBroken = false
    private var calls = 0
    private val now = Instant.ofEpochSecond(5_000)
    private val heart = setOf("/Photos/a.jpg")

    @BeforeEach
    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = synchronized(files) {
                calls++
                answer(request.method, request.url.encodedPath, request.body?.utf8().orEmpty())
            }
        }
        server.start()
    }

    @AfterEach
    fun stop() {
        server.close()
        scope.cancel()
    }

    private fun answer(method: String, path: String, body: String): MockResponse {
        val response = MockResponse.Builder()
        when {
            isBroken -> response.code(503)
            method == "PUT" -> {
                files[path] = body
                response.code(201)
            }
            method == "GET" -> files[path]?.let { response.body(it) } ?: response.code(404)
            method == "PROPFIND" && files.isEmpty() -> response.code(404)
            method == "PROPFIND" -> response.code(207).body(listing())
            else -> response.code(201)
        }
        return response.build()
    }

    private fun listing(): String {
        val folders = files.keys.map { it.substringBeforeLast('/') } + "$ROOT/notes" + ROOT
        return folders.distinct().joinToString("", "<d:multistatus xmlns:d=\"DAV:\">", "</d:multistatus>") {
            "<d:response><d:href>$it/</d:href><d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype>" +
                "</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>"
        }
    }

    private fun store(name: String) =
        PreferenceDataStoreFactory.create(scope = scope) { File(directory, "$name.preferences_pb") }

    private inner class Device(name: String) {
        val marks = PhotoMarkStore(store(name))
        val clients = ClientStore(store("$name-clients"))
        private val http = OkHttpClient()
        private val account = FrameCredentials(server.url("/").toString().trimEnd('/'), "frame", "secret")
        private val access = ClientAccess(http, PropfindParser { KXmlParser() }, ShareApi(http), clients) { account }
        val backup = MarksBackup(marks, access)
    }

    private fun saved(frame: String): SavedMarks? =
        files["$ROOT/$frame/marks.json"]?.let { LinkJson.decode(SavedMarks.serializer(), it) }

    private fun save(frame: String, favorite: String, time: Long) {
        val document = SavedMarks(setOf(favorite), setOf("/Photos/hidden.jpg"), time)
        files["$ROOT/$frame/marks.json"] = LinkJson.encode(SavedMarks.serializer(), document)
    }

    @Test
    fun `hearts reach the cloud also without clients, and only when they change`() = runTest {
        val device = Device("a")
        assertTrue(device.backup.update(now))
        assertNull(device.clients.current().frameId)
        assertEquals(0, calls)
        device.marks.setFavorites(heart, isFavorite = true)
        assertTrue(device.backup.update(now))
        val frame = device.clients.current().frameId.orEmpty()
        assertEquals(SavedMarks(heart, emptySet(), 5_000), saved(frame))
        val before = calls
        assertTrue(device.backup.update(now))
        assertEquals(before, calls)
        // The last heart that goes has to go in the cloud as well
        device.marks.setFavorites(heart, isFavorite = false)
        assertTrue(device.backup.update(now))
        assertEquals(emptySet<String>(), saved(frame)?.favorites)
    }

    @Test
    fun `without the cloud the marks wait`() = runTest {
        val device = Device("a")
        device.marks.setHidden(heart, isHidden = true)
        isBroken = true
        assertFalse(device.backup.update(now))
        assertTrue(device.marks.state.first().isUnsaved)
        isBroken = false
        assertTrue(device.backup.update(now))
        assertFalse(device.marks.state.first().isUnsaved)
        assertEquals(heart, saved(device.clients.current().frameId.orEmpty())?.hidden)
    }

    @Test
    fun `a new device takes over the latest marks of the account`() = runTest {
        save(OLDER, "/Photos/older.jpg", time = 100)
        save(OLD, "/Photos/old.jpg", time = 200)
        files["$ROOT/aaaaaaaaaaaaaaaa/marks.json"] = "not a document"
        val device = Device("new")
        device.marks.await()
        device.marks.setFavorites(heart, isFavorite = true)
        assertTrue(device.backup.update(now))
        val expected = PhotoMarks(heart + "/Photos/old.jpg", setOf("/Photos/hidden.jpg"))
        assertEquals(expected, device.marks.marks.first())
        assertFalse(device.marks.state.first().isAwaited)
        val own = device.clients.current().frameId.orEmpty()
        assertEquals(expected.favorites, saved(own)?.favorites)
        assertEquals(setOf("/Photos/old.jpg"), saved(OLD)?.favorites)
    }

    @Test
    fun `an account without a folder of the frame has no marks`() = runTest {
        val device = Device("new")
        device.marks.await()
        assertTrue(device.backup.update(now))
        assertEquals(PhotoMarks(), device.marks.marks.first())
        assertFalse(device.marks.state.first().isAwaited)
        assertTrue(files.isEmpty())
    }

    @Test
    fun `a device asks again if the cloud does not answer`() = runTest {
        save(OLD, "/Photos/old.jpg", time = 200)
        val device = Device("new")
        device.marks.await()
        isBroken = true
        assertFalse(device.backup.update(now))
        assertTrue(device.marks.state.first().isAwaited)
        isBroken = false
        assertTrue(device.backup.update(now))
        assertEquals(setOf("/Photos/old.jpg"), device.marks.marks.first().favorites)
    }
}

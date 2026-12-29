// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6
package de.schnebeck.photoframe.data.webdav

import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.config.ConnectionError
import de.schnebeck.photoframe.domain.model.FrameConfig
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.FrameSources
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Credentials
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.kxml2.io.KXmlParser

class FolderFinderTest {
    private val server = MockWebServer()
    private val finder = OkHttpClient().let { http ->
        FolderFinder(WebDavClient(http, PropfindParser { KXmlParser() }), OneTimeLogin(http))
    }

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun find(isOneTime: Boolean = false): FolderLookup {
        val credentials = FrameCredentials(server.url("/cloud").toString(), "frame", "scanned")
        val login = ConfigResult.WithoutFolders(FrameConfig(credentials, FrameSources()), isOneTime)
        return runBlocking { finder.find(login) }
    }

    private fun enqueueFolders(vararg names: String) {
        val folders = names.joinToString("") { name ->
            """<d:response><d:href>/cloud/remote.php/dav/files/frame/$name</d:href><d:propstat><d:prop>
            <d:resourcetype><d:collection/></d:resourcetype></d:prop>
            <d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>"""
        }
        val body = """<d:multistatus xmlns:d="DAV:">$folders</d:multistatus>"""
        server.enqueue(MockResponse(code = 207, body = body))
    }

    @Test
    fun `offers the folders by name without the one of the frame`() {
        enqueueFolders("", "sea/", "Stico-Photoframe/", "Family/")
        val found = find() as FolderLookup.Found
        assertEquals(listOf("/Family", "/sea"), found.folders)
        assertEquals("scanned", found.credentials.appPassword)
    }

    @Test
    fun `a one-time password is exchanged first`() {
        server.enqueue(MockResponse(body = """{"ocs":{"meta":{"status":"ok"},"data":{"apppassword":"lasting"}}}"""))
        enqueueFolders("", "Family/")
        val found = find(isOneTime = true) as FolderLookup.Found
        assertEquals("lasting", found.credentials.appPassword)
        val exchange = server.takeRequest()
        assertEquals("/cloud/ocs/v2.php/core/getapppassword-onetime", exchange.url.encodedPath)
        assertEquals("true", exchange.headers["OCS-APIRequest"])
        assertEquals(Credentials.basic("frame", "scanned"), exchange.headers["Authorization"])
        assertEquals(Credentials.basic("frame", "lasting"), server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `a used one-time code is reported as such`() {
        server.enqueue(MockResponse(code = 401))
        assertEquals(FolderLookup.CodeExpired, find(isOneTime = true))
    }

    @Test
    fun `a revoked password is a failed login`() {
        server.enqueue(MockResponse(code = 401))
        assertEquals(ConnectionError.UNAUTHORIZED, (find() as FolderLookup.Failed).reason.error)
    }

    @Test
    fun `a login name without files of its own is reported`() {
        server.enqueue(MockResponse(code = 404))
        assertEquals(FolderLookup.AccountUnknown("frame"), find())
    }
}

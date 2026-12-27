// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.net

import de.schnebeck.photoframe.data.webdav.DavLocator
import de.schnebeck.photoframe.domain.model.FrameCredentials
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/** Loads small texts and pictures from the Nextcloud or from other servers. */
class SourceFetcher(private val http: OkHttpClient) {
    /**
     * [source] is a path inside the Nextcloud or a URL. The login goes only to the origin of the
     * Nextcloud itself; any other server is asked anonymously.
     */
    suspend fun fetchText(source: String, credentials: FrameCredentials?): String {
        val url = resolve(source, credentials)
        val request = Request.Builder().url(url)
        if (credentials != null && url.hasSameOrigin(credentials.serverUrl.toHttpUrl())) {
            val login = Credentials.basic(credentials.user, credentials.appPassword, Charsets.UTF_8)
            request.header("Authorization", login)
        }
        return runInterruptible(Dispatchers.IO) {
            http.newCall(request.build()).execute().use { response ->
                val body = response.requireSuccess().body
                if (body.contentType()?.subtype == HTML_SUBTYPE) {
                    throw MalformedResponseException("Web page instead of data")
                }
                body.readTextBounded(MAX_TEXT_BYTES)
            }
        }
    }

    /** Loads a picture from a public address, without a login. */
    suspend fun fetchFile(address: String, target: File) {
        val request = Request.Builder().url(address).build()
        runInterruptible(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                target.parentFile?.mkdirs()
                response.requireSuccess().body.copyToBounded(target, MAX_FILE_BYTES)
            }
        }
    }

    private fun resolve(source: String, credentials: FrameCredentials?): HttpUrl {
        if (source.startsWith("/")) {
            val account = credentials ?: throw MalformedResponseException("No account for $source")
            return DavLocator(account).urlFor(source)
        }
        return source.toHttpUrlOrNull() ?: throw MalformedResponseException("Not a URL")
    }

    private fun HttpUrl.hasSameOrigin(other: HttpUrl): Boolean =
        scheme == other.scheme && host == other.host && port == other.port

    private companion object {
        const val MAX_TEXT_BYTES = 2L * 1024L * 1024L
        const val MAX_FILE_BYTES = 20L * 1024L * 1024L
        const val HTML_SUBTYPE = "html"
    }
}

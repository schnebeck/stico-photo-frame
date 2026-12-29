// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6
package de.schnebeck.photoframe.data.config

import java.net.URLDecoder

/** Access data as a Nextcloud shows them in a QR code. */
internal data class NextcloudLogin(
    val server: String,
    val user: String,
    val password: String,
    /** The password serves for a single request, which exchanges it for a lasting one. */
    val isOneTime: Boolean,
) {
    /** Leaves the password out, so that it cannot end up in a log. */
    override fun toString(): String = "NextcloudLogin(server=$server, user=$user)"
}

/**
 * Reads the login codes of a Nextcloud: `nc://login/user:<name>&password:<password>&server:<address>`.
 * The security settings show one with every new app password. The code in the account menu has the
 * same parts and begins with `nc://onetime-login/`.
 */
internal object NextcloudLoginCode {
    private const val LASTING = "nc://login/"
    private const val ONE_TIME = "nc://onetime-login/"

    /** Null if [payload] is another kind of code. Missing parts are empty. */
    fun parse(payload: String): NextcloudLogin? {
        val prefix = listOf(LASTING, ONE_TIME).firstOrNull { payload.startsWith(it) } ?: return null
        val parts = payload.removePrefix(prefix).split('&').associate { part ->
            part.substringBefore(':') to decoded(part.substringAfter(':', ""))
        }
        return NextcloudLogin(
            server = parts["server"].orEmpty(),
            user = parts["user"].orEmpty(),
            password = parts["password"].orEmpty(),
            isOneTime = prefix == ONE_TIME,
        )
    }

    /** The codes on the web pages are plain text, in which a plus sign is part of the name. */
    private fun decoded(value: String): String = try {
        URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        value
    }
}

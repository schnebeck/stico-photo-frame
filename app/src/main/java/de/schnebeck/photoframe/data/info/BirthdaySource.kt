// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.data.webdav.WebDavClient
import de.schnebeck.photoframe.domain.model.FrameCredentials

/**
 * Loads birthdays as iCalendar text. A Nextcloud keeps a birthday calendar for each account, filled
 * from the contacts of the account and from address books others share with it.
 */
class BirthdaySource(
    private val fetcher: SourceFetcher,
    private val webDav: WebDavClient,
) {
    /** Takes the calendar at [otherCalendar] instead, if one is given. */
    suspend fun load(credentials: FrameCredentials, otherCalendar: String?): String {
        val calendars = if (otherCalendar == null) webDav.birthdayCalendars(credentials) else listOf(otherCalendar)
        return calendars.map { fetcher.fetchText(it, credentials) }.joinToString("\n")
    }
}

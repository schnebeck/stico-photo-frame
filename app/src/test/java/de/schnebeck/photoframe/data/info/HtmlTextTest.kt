// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HtmlTextTest {
    @Test
    fun `markup becomes text`() {
        assertEquals("a < b & \u00FC \u2013 &unknown;", HtmlText.plain("a &lt; b &amp; &#252; &#x2013; &unknown;", 80))
        assertEquals("text", HtmlText.plain("<style>.a{color:red}</style><b>text</b>", 80))
        assertEquals("&lt;", HtmlText.plain("&amp;lt;", 80))
    }
}

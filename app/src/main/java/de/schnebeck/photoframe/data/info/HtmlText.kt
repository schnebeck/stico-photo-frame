// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.domain.info.TextSanitizer

/** Reduces a fragment of HTML to its text. */
object HtmlText {
    private val options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    private val hidden = Regex("<(script|style)\\b.*?</\\1\\s*>", options)
    private val lineEnd = Regex("<br\\b[^>]*>|</(p|div|li|tr|td)\\s*>", options)
    private val tag = Regex("<[^>]*>")
    private val entity = Regex("&(#x[0-9a-fA-F]{1,6}|#[0-9]{1,7}|[a-zA-Z]{2,8});")
    private val names = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")

    fun plain(html: String, maxLength: Int): String {
        val text = html.replace(hidden, "").replace(lineEnd, " ").replace(tag, "")
        return TextSanitizer.singleLine(text.replace(entity) { decode(it) }, maxLength)
    }

    /** An unknown entity stays as it is written. */
    private fun decode(match: MatchResult): String {
        val name = match.groupValues[1]
        val code = when {
            name.startsWith("#x") -> name.drop(2).toInt(radix = 16)
            name.startsWith("#") -> name.drop(1).toInt()
            else -> return names[name] ?: match.value
        }
        return if (Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

/** Finds the words of a headline that may be the name of a person. */
object HeadlineNames {
    private const val MAX_NAMES = 4
    private const val MAX_WORDS = 4
    private const val PAIR = 2
    private val punctuation = "\u00BB\u00AB\u201E\u201C\u201D\"',.!?".toCharArray()
    private val nameWord = Regex("[\\p{Lu}\\d][\\p{L}\\d.'\u2019-]*")
    private val particles = setOf("von", "van", "de", "der", "da", "di", "zu", "bin")

    /**
     * The most likely ones first. What stands before a colon usually is the person a report is about;
     * apart from that a name is a series of capitalised words. German also capitalises nouns, so the
     * last two words of a series are tried on their own.
     */
    fun candidates(headline: String): List<String> {
        val start = headline.substringBefore(": ", missingDelimiterValue = "").trim()
        val leading = listOf(start).filter { it.isNotEmpty() && words(it).size <= MAX_WORDS && isPlain(it) }
        val series = seriesOf(words(headline)).flatMap { names ->
            val whole = names.joinToString(" ")
            val pair = names.takeLast(PAIR).joinToString(" ")
            listOf(whole, pair).filter { names.size <= MAX_WORDS || it != whole }
        }
        return (leading + series).distinct().take(MAX_NAMES)
    }

    /** Series of at least two words that can belong to a name; a punctuation mark ends each one. */
    private fun seriesOf(words: List<String>): List<List<String>> {
        val found = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        fun finish() {
            val names = current.dropLastWhile { it in particles }
            if (names.size >= PAIR) {
                found += names
            }
            current = mutableListOf()
        }
        for (word in words) {
            val bare = word.trim(*punctuation).removeSuffix(":")
            val isPart = nameWord.matches(bare) || (bare in particles && current.isNotEmpty())
            if (isPart) {
                current += bare
            }
            if (!isPart || word.last() in ",:!?") {
                finish()
            }
        }
        finish()
        return found
    }

    private fun words(text: String): List<String> = text.split(' ').filter(String::isNotEmpty)

    /** Some characters have a meaning in the titles of an encyclopedia. */
    private fun isPlain(text: String): Boolean = text.none { it in "|#<>[]{}_" }
}

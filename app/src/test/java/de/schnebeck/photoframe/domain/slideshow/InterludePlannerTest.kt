// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.domain.model.InterludeSettings
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InterludePlannerTest {
    private val time = TestTimeSource()
    private val planner = InterludePlanner(time)
    private val all = Interlude.entries.toSet()

    /** Shows photos of 30 seconds each and counts the pages between them. */
    private fun run(photos: Int, settings: InterludeSettings, available: Set<Interlude> = all): List<Interlude?> =
        List(photos) {
            time += 30.seconds
            planner.next(settings, available)?.also(planner::onShown)
        }

    @Test
    fun `within an hour the pages appear as often as chosen`() {
        val counts = run(photos = 240, InterludeSettings()).filterNotNull().groupingBy { it }.eachCount()
        assertEquals(2, counts[Interlude.QUOTE])
        assertTrue(counts.getValue(Interlude.WEATHER) in 7..8, "$counts")
        assertTrue(counts.getValue(Interlude.OVERVIEW) in 10..12, "$counts")
    }

    @Test
    fun `there are always photos between two pages`() {
        val shortest = InterludeSettings(
            overviewMinutes = 5,
            weatherMinutes = 5,
            newsMinutes = 5,
            quoteMinutes = 5,
        )
        val pages = run(photos = 200, shortest)
        assertFalse(pages.zipWithNext().any { (first, second) -> first != null && second != null })
        assertTrue(pages.filterNotNull().toSet() == all)
    }

    @Test
    fun `a page on request or without content never comes by itself`() {
        val settings = InterludeSettings(
            overviewMinutes = InterludeSettings.ON_REQUEST,
            weatherMinutes = 5,
            newsMinutes = 5,
            quoteMinutes = 5,
            hasQuote = false,
            hasNews = false,
        )
        assertEquals(setOf(Interlude.WEATHER), run(photos = 100, settings).filterNotNull().toSet())
        assertTrue(run(photos = 100, settings, available = setOf(Interlude.OVERVIEW)).all { it == null })
    }

    @Test
    fun `a page somebody has opened starts its interval again`() {
        val settings = InterludeSettings(overviewMinutes = 10, weatherMinutes = 0, quoteMinutes = 0)
        time += 9.minutes
        planner.onShown(Interlude.OVERVIEW)
        repeat(3) { assertNull(planner.next(settings, all)) }
        time += 10.minutes
        assertEquals(Interlude.OVERVIEW, planner.next(settings, all))
    }
}

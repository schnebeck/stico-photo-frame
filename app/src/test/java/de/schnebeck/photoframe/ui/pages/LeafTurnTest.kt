// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.runtime.BroadcastFrameClock
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val NANOS_PER_MILLI = 1_000_000L

@OptIn(ExperimentalCoroutinesApi::class)
class LeafTurnTest {
    private val clock = BroadcastFrameClock()
    private val newYear = LocalDate.of(2027, 1, 1)
    private var millis = 0L

    private fun TestScope.turn() = LeafTurn(CoroutineScope(backgroundScope.coroutineContext + clock))

    private fun TestScope.pass(duration: Long) {
        repeat((duration / 20).toInt()) {
            runCurrent()
            millis += 20
            clock.sendFrame(millis * NANOS_PER_MILLI)
        }
        runCurrent()
    }

    @Test
    fun `the leaf of the earlier day goes up to the next day`() = runTest {
        val turn = turn()
        turn.play(newYear, newYear.plusDays(1))
        assertEquals(newYear, turn.moving?.date)
        assertEquals(newYear.plusDays(1), turn.moving?.below)
        assertEquals(0f, turn.moving?.lift?.value)
        pass(300)
        assertTrue(turn.moving!!.lift.value in 0.1f..0.9f)
        pass(500)
        assertNull(turn.moving)
    }

    @Test
    fun `the leaf of the day before comes down and covers the other one`() = runTest {
        val turn = turn()
        turn.play(newYear, newYear.minusDays(1))
        assertEquals(newYear.minusDays(1), turn.moving?.date)
        assertEquals(newYear, turn.moving?.below)
        assertEquals(1f, turn.moving?.lift?.value)
        assertEquals(0f, turn.moving?.arrival)
        pass(300)
        assertTrue(turn.moving!!.arrival in 0.1f..0.95f)
        pass(500)
        assertNull(turn.moving)
    }

    @Test
    fun `a second turn takes the place of the first one`() = runTest {
        val turn = turn()
        turn.play(newYear, newYear.plusDays(1))
        pass(200)
        turn.play(newYear.plusDays(1), newYear.plusDays(2))
        pass(500)
        assertEquals(newYear.plusDays(1), turn.moving?.date)
        pass(300)
        assertNull(turn.moving)
    }

    @Test
    fun `the last leaf gives way a little and stays`() = runTest {
        val turn = turn()
        turn.nudge(newYear)
        pass(160)
        assertEquals(newYear, turn.moving?.date)
        assertTrue(turn.moving!!.lift.value in 0.02f..0.2f)
        assertEquals(1f, turn.moving?.arrival)
        pass(400)
        assertNull(turn.moving)
    }
}

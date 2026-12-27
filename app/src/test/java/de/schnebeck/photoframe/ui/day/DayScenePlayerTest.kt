// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.day

import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.info.QuotePace
import io.mockk.mockk
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.advanceTimeBy
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DayScenePlayerTest {
    private val quote = Quote("Slow and steady, always.", "Someone")
    private val picture = mockk<LoadedDayPicture>()
    private val readingTime = QuotePace.words(quote.text).fold(Duration.ZERO) { sum, word ->
        sum + QuotePace.durationOf(word)
    }

    private fun TestScope.advance(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun `every word stands out, then the quote rests and gives way to the picture`() = runTest {
        val player = DayScenePlayer()
        val job = launch { player.play(quote, picture) }
        runCurrent()
        assertEquals(DayScene.BEFORE_FIRST_WORD, player.scene.value!!.activeWord)
        advance(DayScenePlayer.APPEAR_TIME)
        QuotePace.words(quote.text).forEachIndexed { index, word ->
            assertEquals(index, player.scene.value!!.activeWord)
            advance(QuotePace.durationOf(word))
        }
        assertTrue(player.scene.value!!.isRead)
        advance(6.seconds - 1.seconds)
        assertTrue(player.scene.value!!.showsQuote)
        advance(1.seconds)
        assertFalse(player.scene.value!!.showsQuote)
        advance(DayScenePlayer.FADE_TIME + 9.seconds)
        assertEquals(picture, player.scene.value!!.picture)
        advance(1.seconds)
        assertNull(player.scene.value)
        assertTrue(job.isCompleted)
    }

    @Test
    fun `missing parts shorten the scene`() = runTest {
        val player = DayScenePlayer()
        player.play(null, null)
        assertEquals(0L, currentTime)
        player.play(null, picture)
        assertEquals((DayScenePlayer.APPEAR_TIME + 10.seconds).inWholeMilliseconds, currentTime)
        val start = currentTime
        player.play(quote, null)
        val expected = DayScenePlayer.APPEAR_TIME + readingTime + 6.seconds + DayScenePlayer.FADE_TIME
        assertEquals(expected.inWholeMilliseconds, currentTime - start)
    }

    @Test
    fun `a cancelled scene disappears`() = runTest {
        val player = DayScenePlayer()
        val job = launch { player.play(quote, picture) }
        advance(3.seconds)
        job.cancel()
        runCurrent()
        assertNull(player.scene.value)
    }

    @Test
    fun `the picture stays until the time of a page is over`() = runTest {
        DayScenePlayer().play(quote, picture, minimum = 90.seconds)
        assertEquals(90_000L, currentTime)
        val start = currentTime
        DayScenePlayer().play(quote, null, minimum = 60.seconds)
        assertEquals(60_000L, currentTime - start)
    }
}

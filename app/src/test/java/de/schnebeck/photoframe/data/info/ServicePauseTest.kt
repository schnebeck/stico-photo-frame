// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.HttpStatusException
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ServicePauseTest {
    private val time = TestTimeSource()
    private val pause = ServicePause(time)

    @Test
    fun `a refusal lasts longer than a failure`() {
        assertTrue(pause.isOver)
        pause.beginAfter(IOException("no network"))
        assertFalse(pause.isOver)
        time += 1.minutes
        assertTrue(pause.isOver)
        listOf(403, 429).forEach { code ->
            pause.beginAfter(HttpStatusException(code))
            time += 2.hours
            assertFalse(pause.isOver)
            time += 1.hours
            assertTrue(pause.isOver)
        }
    }

    @Test
    fun `an answer ends the pause`() {
        pause.beginAfter(HttpStatusException(403))
        pause.cancel()
        assertTrue(pause.isOver)
    }
}

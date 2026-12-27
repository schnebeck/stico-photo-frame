// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.domain.model.FrameCredentials
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PushAlarmTest {
    private val account = mockk<FrameCredentials>()
    private val connection = mockk<PushConnection>()
    private val alarm = PushAlarm(connection)
    private val address = "https://a.example/push/ws".toHttpUrl()

    @Test
    fun `the login ends the pause`() = runTest {
        coEvery { connection.endpoint(account) } returns address
        every { connection.changes(account, address) } returns flow {
            emit(Unit)
            awaitCancellation()
        }
        backgroundScope.launch { alarm.listen(account) }
        alarm.await(1.hours)
        assertEquals(0L, currentTime)
        assertTrue(alarm.isConnected)
        assertEquals(true, alarm.isWorking.value)
        alarm.await(1.hours)
        assertEquals(1.hours.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `a cloud without the service is asked again after a while`() = runTest {
        coEvery { connection.endpoint(account) } returns null
        backgroundScope.launch { alarm.listen(account) }
        runCurrent()
        assertEquals(false, alarm.isWorking.value)
        coEvery { connection.endpoint(account) } returns address
        every { connection.changes(account, address) } returns flow {
            emit(Unit)
            awaitCancellation()
        }
        advanceTimeBy(6.minutes)
        assertEquals(true, alarm.isWorking.value)
    }

    @Test
    fun `an address where nobody answers does not count as a service`() = runTest {
        coEvery { connection.endpoint(account) } returns address
        every { connection.changes(account, address) } returns flow { throw IOException() }
        backgroundScope.launch { alarm.listen(account) }
        runCurrent()
        assertEquals(null, alarm.isWorking.value)
        advanceTimeBy(40.seconds)
        assertEquals(false, alarm.isWorking.value)
        assertFalse(alarm.isConnected)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.link.ReportGap
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PushAlarmTest {
    private val account = mockk<FrameCredentials>()
    private val connection = mockk<PushConnection>()
    private val address = "https://a.example/push/ws".toHttpUrl()
    private var changes = 0
    private var reports = Channel<PushEvent>(Channel.UNLIMITED)

    /** Whether the service learns that a file has changed. */
    private var hearsChanges = true

    /** A service that accepts every login; closing [reports] breaks the connection. */
    private fun TestScope.alarmWithService(): PushAlarm {
        coEvery { connection.endpoint(account) } returns address
        every { connection.events(account, address) } answers {
            flow {
                reports = Channel(Channel.UNLIMITED)
                emit(PushEvent.LOGIN)
                emitAll(reports.receiveAsFlow())
                throw IOException()
            }
        }
        return PushAlarm(connection, testTimeSource)
    }

    @Test
    fun `the frame can end the pause by itself`() = runTest {
        val alarm = PushAlarm(connection, testTimeSource)
        alarm.ring()
        alarm.await(1.hours)
        assertEquals(0L, testScheduler.currentTime)
    }

    private fun TestScope.listen(alarm: PushAlarm) = backgroundScope.launch {
        alarm.listen(account) {
            changes++
            if (hearsChanges) {
                backgroundScope.launch {
                    delay(REPORT_TIME)
                    reports.send(PushEvent.CHANGE)
                }
            }
        }
    }

    /** [advanceTimeBy] leaves out what is due at the very end. */
    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun `the login and a report end the pause`() = runTest {
        val alarm = alarmWithService()
        listen(alarm)
        alarm.await(1.hours)
        assertEquals(0L, currentTime)
        assertFalse(alarm.isReporting)
        alarm.await(1.hours)
        assertEquals(REPORT_TIME.inWholeMilliseconds, currentTime)
        assertTrue(alarm.isReporting)
        assertEquals(null, alarm.gap.value)
        alarm.await(1.hours)
        assertEquals((1.hours + REPORT_TIME).inWholeMilliseconds, currentTime)
        assertEquals(1, changes)
    }

    @Test
    fun `a service that stays silent after a change is found out`() = runTest {
        val alarm = alarmWithService()
        hearsChanges = false
        listen(alarm)
        pass(14.seconds)
        assertEquals(null, alarm.gap.value)
        pass(1.seconds)
        assertEquals(ReportGap.MUTE, alarm.gap.value)
        assertFalse(alarm.isReporting)
        pass(30.minutes)
        assertEquals(2, changes)
        // The change of somebody else proves just as well that it works
        reports.send(PushEvent.CHANGE)
        runCurrent()
        assertEquals(null, alarm.gap.value)
        assertTrue(alarm.isReporting)
        pass(2.hours)
        assertEquals(2, changes)
    }

    @Test
    fun `a connection that often breaks is not tested each time`() = runTest {
        val alarm = alarmWithService()
        listen(alarm)
        pass(1.minutes)
        repeat(3) {
            reports.close()
            pass(1.minutes)
            assertTrue(alarm.isReporting)
        }
        assertEquals(1, changes)
        // The trust does not last, in case the service has fallen silent meanwhile
        hearsChanges = false
        pass(10.minutes)
        assertEquals(2, changes)
        assertEquals(ReportGap.MUTE, alarm.gap.value)
        assertFalse(alarm.isReporting)
    }

    @Test
    fun `a test that cannot be carried out says nothing about the service`() = runTest {
        val alarm = alarmWithService()
        backgroundScope.launch {
            alarm.listen(account) {
                changes++
                throw IOException()
            }
        }
        pass(1.hours)
        assertEquals(3, changes)
        assertEquals(null, alarm.gap.value)
        assertFalse(alarm.isReporting)
    }

    @Test
    fun `a cloud without the service is asked again after a while`() = runTest {
        val alarm = alarmWithService()
        coEvery { connection.endpoint(account) } returns null
        listen(alarm)
        runCurrent()
        assertEquals(ReportGap.MISSING, alarm.gap.value)
        coEvery { connection.endpoint(account) } returns address
        pass(6.minutes)
        assertEquals(null, alarm.gap.value)
        assertTrue(alarm.isReporting)
    }

    @Test
    fun `an address where nobody answers does not count as a service`() = runTest {
        val alarm = alarmWithService()
        every { connection.events(account, address) } returns flow { throw IOException() }
        listen(alarm)
        runCurrent()
        assertEquals(null, alarm.gap.value)
        pass(40.seconds)
        assertEquals(ReportGap.UNANSWERED, alarm.gap.value)
        assertFalse(alarm.isReporting)
        assertEquals(0, changes)
    }

    private companion object {
        val REPORT_TIME = 1.seconds
    }
}

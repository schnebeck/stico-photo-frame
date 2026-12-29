// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.link.ReportGap
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl

/**
 * Ends the pause between two looks into the cloud as soon as the server reports a change. That needs
 * the app "Client Push" on the Nextcloud. A login alone proves nothing, because the service may be
 * cut off from the files; so the frame changes a file of its own and waits for the report.
 */
class PushAlarm(
    private val connection: PushConnection,
    private val clock: TimeSource = TimeSource.Monotonic,
) {
    private val alarms = Channel<Unit>(Channel.CONFLATED)
    private val mutableGap = MutableStateFlow<ReportGap?>(null)

    @Volatile
    private var failures = 0

    @Volatile
    private var lastReport: TimeMark? = null

    /** Why changes are not reported; null if they are, and until the first attempt has shown it. */
    val gap: StateFlow<ReportGap?> = mutableGap.asStateFlow()

    /** Whether there is a connection on which reports arrive. */
    @Volatile
    var isReporting = false
        private set

    /** Ends the pause at once. While the frame itself writes many files, the server reports changes a minute late. */
    fun ring() {
        alarms.trySend(Unit)
    }

    /** Holds the connection until the caller is cancelled. The test calls [change] to cause a report. */
    suspend fun listen(credentials: FrameCredentials, change: suspend () -> Unit) {
        failures = 0
        while (true) {
            var hasAddress = false
            try {
                val endpoint = connection.endpoint(credentials)
                if (endpoint == null) {
                    mutableGap.value = ReportGap.MISSING
                    delay(SEARCH_TIME)
                    continue
                }
                hasAddress = true
                hold(credentials, endpoint, change)
            } catch (e: IOException) {
                Log.i(TAG, "No push connection: ${e.javaClass.simpleName}")
            } finally {
                isReporting = false
            }
            failures++
            if (hasAddress && failures >= MAX_FAILURES) {
                mutableGap.value = ReportGap.UNANSWERED
            }
            delay((RECONNECT_TIME * failures).coerceAtMost(LONGEST_PAUSE))
        }
    }

    /** Waits for the next change, at most for [interval]. The login counts as a change, too. */
    suspend fun await(interval: Duration) {
        withTimeoutOrNull(interval) { alarms.receive() }
    }

    private suspend fun hold(credentials: FrameCredentials, endpoint: HttpUrl, change: suspend () -> Unit) =
        coroutineScope {
            val report = CompletableDeferred<Unit>()
            connection.events(credentials, endpoint).collect { event ->
                if (event == PushEvent.CHANGE) {
                    lastReport = clock.markNow()
                    report.complete(Unit)
                }
                val trust = trustLeft()
                if (trust.isPositive()) {
                    onWorking()
                }
                if (event == PushEvent.LOGIN) {
                    launch { test(report, trust, change) }
                }
                alarms.trySend(Unit)
            }
            coroutineContext.cancelChildren()
        }

    private fun onWorking() {
        failures = 0
        isReporting = true
        mutableGap.value = null
    }

    private fun trustLeft(): Duration = lastReport?.let { TRUST_TIME - it.elapsedNow() } ?: Duration.ZERO

    /** Ends with the first report, whatever has caused it. During the [trust] it only waits. */
    private suspend fun test(report: Deferred<Unit>, trust: Duration, change: suspend () -> Unit) {
        withTimeoutOrNull(trust) { report.await() }
        while (!report.isCompleted) {
            try {
                change()
                if (withTimeoutOrNull(PATIENCE) { report.await() } == null) {
                    Log.i(TAG, "The push service does not report a change")
                    failures = 0
                    isReporting = false
                    mutableGap.value = ReportGap.MUTE
                }
            } catch (e: IOException) {
                Log.i(TAG, "The push service cannot be tested: ${e.javaClass.simpleName}")
            }
            withTimeoutOrNull(TEST_INTERVAL) { report.await() }
        }
        // The report may have come at the very moment in which the patience ended
        onWorking()
    }

    private companion object {
        const val TAG = "PushAlarm"
        const val MAX_FAILURES = 3
        val RECONNECT_TIME = 10.seconds
        val LONGEST_PAUSE = 2.minutes

        /** Somebody may be installing the app right now. */
        val SEARCH_TIME = 5.minutes

        /** The service reports within a second, on a busy server within a few. */
        val PATIENCE = 15.seconds

        /** A restart of the service breaks the connection and leads to a test at once. */
        val TEST_INTERVAL = 30.minutes

        /** A connection that often breaks shall not cause a test each time. */
        val TRUST_TIME = 10.minutes
    }
}

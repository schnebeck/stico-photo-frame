// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.domain.model.FrameCredentials
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Ends the pause between two looks into the cloud as soon as the server reports a change. That needs
 * the app "Client Push" on the Nextcloud.
 */
class PushAlarm(private val connection: PushConnection) {
    private val alarms = Channel<Unit>(Channel.CONFLATED)
    private val mutableWorking = MutableStateFlow<Boolean?>(null)

    /** Whether the server reports changes; null until the first attempt has shown it. */
    val isWorking: StateFlow<Boolean?> = mutableWorking.asStateFlow()

    @Volatile
    var isConnected = false
        private set

    /** Holds the connection until the caller is cancelled. */
    suspend fun listen(credentials: FrameCredentials) {
        var failures = 0
        while (true) {
            var hasAddress = false
            try {
                val endpoint = connection.endpoint(credentials)
                if (endpoint == null) {
                    mutableWorking.value = false
                    delay(SEARCH_TIME)
                    continue
                }
                hasAddress = true
                connection.changes(credentials, endpoint).collect {
                    failures = 0
                    isConnected = true
                    mutableWorking.value = true
                    alarms.trySend(Unit)
                }
            } catch (e: IOException) {
                Log.i(TAG, "No push connection: ${e.javaClass.simpleName}")
            } finally {
                isConnected = false
            }
            failures++
            if (hasAddress && failures >= MAX_FAILURES) {
                // The server names an address, but nobody answers there
                mutableWorking.value = false
            }
            delay((RECONNECT_TIME * failures).coerceAtMost(LONGEST_PAUSE))
        }
    }

    /** Waits for the next change, at most for [interval]. The login counts as a change, too. */
    suspend fun await(interval: Duration) {
        withTimeoutOrNull(interval) { alarms.receive() }
    }

    private companion object {
        const val TAG = "PushAlarm"
        const val MAX_FAILURES = 3
        val RECONNECT_TIME = 10.seconds
        val LONGEST_PAUSE = 2.minutes

        /** Somebody may be installing the app right now. */
        val SEARCH_TIME = 5.minutes
    }
}

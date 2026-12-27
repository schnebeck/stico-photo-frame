// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import android.util.Log
import de.schnebeck.photoframe.data.net.HttpStatusException
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

typealias Loader = suspend () -> String

/** Renews stored answers and keeps the old ones if a source does not answer. */
class SourceUpdater {
    private val pauses = mutableMapOf<String, TimeMark>()

    /** Without a [load] function the source is not in use and its answer is removed. */
    suspend fun update(cache: CachedSource<*>, isDue: Boolean, load: Loader?): Boolean =
        problemOf(cache, isDue, load) == null

    /** Public services are spared: after a refusal they are left alone for a while. */
    suspend fun updateSparingly(cache: CachedSource<*>, isDue: Boolean, load: Loader?): Boolean {
        if (load != null && pauses[cache.name]?.hasPassedNow() == false) {
            return false
        }
        val problem = problemOf(cache, isDue, load)
        if (problem == null) {
            pauses.remove(cache.name)
        } else {
            val isRefused = problem is HttpStatusException && problem.code in refusals
            pauses[cache.name] = TimeSource.Monotonic.markNow() +
                if (isRefused) PAUSE_AFTER_REFUSAL else PAUSE_AFTER_FAILURE
        }
        return problem == null
    }

    private suspend fun problemOf(cache: CachedSource<*>, isDue: Boolean, load: Loader?): IOException? {
        if (load == null) {
            cache.clear()
            return null
        }
        if (!isDue) {
            return null
        }
        return try {
            cache.store(load())
            null
        } catch (e: IOException) {
            Log.w(TAG, "No answer for ${cache.name}: ${e.message}")
            e
        }
    }

    private companion object {
        const val TAG = "SourceUpdater"
        val PAUSE_AFTER_FAILURE = 1.minutes

        /** Forbidden and too many requests: asking again soon only prolongs the refusal. */
        val refusals = setOf(403, 429)
        val PAUSE_AFTER_REFUSAL = 3.hours
    }
}

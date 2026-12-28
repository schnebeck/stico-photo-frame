// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.HttpStatusException
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Spares a public service: after a failure, and longer after a refusal, it is left alone for a while. */
class ServicePause(private val time: TimeSource = TimeSource.Monotonic) {
    private var end: TimeMark? = null

    val isOver: Boolean
        get() = end?.hasPassedNow() != false

    fun beginAfter(problem: IOException) {
        val isRefused = problem is HttpStatusException && problem.code in refusals
        end = time.markNow() + if (isRefused) AFTER_REFUSAL else AFTER_FAILURE
    }

    fun cancel() {
        end = null
    }

    private companion object {
        val AFTER_FAILURE = 1.minutes

        /** Forbidden and too many requests: asking again soon only prolongs the refusal. */
        val refusals = setOf(403, 429)
        val AFTER_REFUSAL = 3.hours
    }
}

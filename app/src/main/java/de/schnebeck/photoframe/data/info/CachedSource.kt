// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** The last answer of one source: the text in [file], the parsed form in [value]. */
class CachedSource<T>(
    private val file: File,
    private val empty: T,
    private val parse: (text: String, fetchedAt: Instant) -> T,
) {
    private val mutableValue = MutableStateFlow(empty)
    val value: StateFlow<T> = mutableValue.asStateFlow()
    val name: String = file.name

    suspend fun loadStored() = withContext(Dispatchers.IO) {
        if (file.exists()) {
            try {
                mutableValue.value = parse(file.readText(), Instant.ofEpochMilli(file.lastModified()))
            } catch (_: IOException) {
                file.delete()
            }
        }
    }

    /** Parses first, so that an unusable answer does not replace a good one. */
    suspend fun store(text: String) = withContext(Dispatchers.IO) {
        val parsed = parse(text, Instant.now())
        file.parentFile?.mkdirs()
        file.writeText(text)
        mutableValue.value = parsed
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        file.delete()
        mutableValue.value = empty
    }

    fun isFromToday(): Boolean = file.exists() &&
        Instant.ofEpochMilli(file.lastModified()).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()

    fun isYoungerThan(age: Duration): Boolean {
        val fileAge = Duration.between(Instant.ofEpochMilli(file.lastModified()), Instant.now())
        return file.exists() && !fileAge.isNegative && fileAge < age
    }
}

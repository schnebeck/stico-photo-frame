// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import android.util.Log
import de.schnebeck.photoframe.data.config.CredentialStore
import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.info.Birthday
import de.schnebeck.photoframe.domain.info.DayPicture
import de.schnebeck.photoframe.domain.info.Holiday
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.info.Quotes
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.WeatherPlace
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import java.util.Locale
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FrameInfo(
    val weather: WeatherReport? = null,
    val birthdays: List<Birthday> = emptyList(),
    val quotes: List<Quote> = emptyList(),
    val picture: DayPicture? = null,
    val holidays: List<Holiday> = emptyList(),
    /** Town the holidays apply to. */
    val town: String? = null,
) {
    /** Whether the page with quote and picture of the day has something to show. */
    val hasQuote: Boolean
        get() = quotes.isNotEmpty() || picture != null
}

/**
 * Weather, special days, quotes and picture of the day, each with the last good answer kept for times
 * without network.
 */
class InfoRepository(
    directory: File,
    private val fetcher: SourceFetcher,
    private val credentials: CredentialStore,
    private val settings: SettingsRepository,
    private val weatherSource: WeatherSource,
    private val birthdaySource: BirthdaySource,
    private val holidaySource: HolidaySource,
) {
    private val mutex = Mutex()
    private val pauses = mutableMapOf<String, TimeMark>()
    private val weather = CachedSource<WeatherReport?>(File(directory, "weather.json"), null, OpenMeteo::parse)
    private val birthdays = CachedSource(File(directory, "birthdays.ics"), emptyList()) { text, _ ->
        IcsBirthdayParser.parse(text)
    }
    private val ownQuotes = CachedSource(File(directory, "quotes.txt"), emptyList()) { text, _ ->
        Quotes.parse(text)
    }
    private val dailyQuote = CachedSource(File(directory, "quote.json"), emptyList()) { text, _ ->
        listOf(QuoteService.parse(text))
    }
    private val pictures = PictureService(directory, fetcher)
    private val picture = CachedSource<DayPicture?>(File(directory, "picture.json"), null) { text, _ ->
        pictures.parse(text)
    }
    private val holidays = CachedSource<LocalHolidays?>(File(directory, "holidays.json"), null) { text, _ ->
        holidaySource.parse(text)
    }
    private val sources = listOf(weather, birthdays, ownQuotes, dailyQuote, picture, holidays)

    /** Own quotes replace those of the service; only one of both is in use. */
    val info: Flow<FrameInfo> =
        combine(
            weather.value,
            birthdays.value,
            ownQuotes.value,
            dailyQuote.value,
            picture.value,
        ) { report, days, own, daily, picture ->
            FrameInfo(report, days, own.ifEmpty { daily }, picture)
        }.combine(holidays.value) { info, local ->
            info.copy(holidays = local?.days.orEmpty(), town = local?.town)
        }

    /** Shows the stored answers right after the start. */
    suspend fun loadStored() = mutex.withLock {
        sources.forEach { it.loadStored() }
    }

    /**
     * Asks the sources whose answer is old, or all of them. Without a place there is no request for
     * weather and holidays, without the page of the quote none for quote and picture. Returns false
     * if a source did not answer.
     */
    suspend fun refresh(isForced: Boolean): Boolean = mutex.withLock {
        val account = credentials.current()
        val results = if (account == null) {
            pictures.clear()
            sources.map { update(it, isDue = true, load = null) }
        } else {
            refresh(account, isForced)
        }
        results.all { it }
    }

    private suspend fun refresh(account: FrameCredentials, isForced: Boolean): List<Boolean> {
        val origins = settings.currentSources()
        val language = Locale.getDefault().language
        val ownSource = origins.quotesSource
        val loadQuotes: Loader? = ownSource?.let { source -> { fetcher.fetchText(source, account) } }
        val loadDaily: Loader? = if (ownSource == null) ({ QuoteService.load(fetcher, language) }) else null
        val results = mutableListOf<Boolean>()
        val loadWeather: Loader? = origins.weatherPlace?.let { place -> { weatherSource.load(place, language) } }
        results += update(weather, isForced || !weather.isYoungerThan(WEATHER_MAX_AGE), loadWeather)
        results += update(birthdays, isForced || !birthdays.isYoungerThan(TEXT_MAX_AGE)) {
            birthdaySource.load(account, origins.birthdayIcsUrl)
        }
        results += updateHolidays(origins.weatherPlace, language)
        if (settings.currentSettings().interludes.hasQuote) {
            results += update(ownQuotes, isForced || !ownQuotes.isYoungerThan(TEXT_MAX_AGE), loadQuotes)
            // Never forced: quote and picture stay the same all day
            results += updateSparingly(dailyQuote, !dailyQuote.isFromToday(), loadDaily)
            results += updateSparingly(picture, !picture.isFromToday()) { pictures.load(LocalDate.now(), language) }
        }
        return results
    }

    /** Never forced: holidays change with the place only. Those of another place are not shown. */
    private suspend fun updateHolidays(place: WeatherPlace?, language: String): Boolean {
        if (place == null) {
            return update(holidays, isDue = true, load = null)
        }
        val key = try {
            holidaySource.keyOf(place, language)
        } catch (e: IOException) {
            Log.w(TAG, "No place for the holidays: ${e.message}")
            return false
        }
        val stored = holidays.value.value
        if (stored != null && stored.key != key) {
            holidays.clear()
        }
        return updateSparingly(holidays, !holidays.isYoungerThan(HOLIDAYS_MAX_AGE)) {
            holidaySource.load(place, LocalDate.now(), language)
        }
    }

    /** Public services are spared: after a refusal they are left alone for a while. */
    private suspend fun updateSparingly(cache: CachedSource<*>, isDue: Boolean, load: Loader?): Boolean {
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

    private suspend fun update(cache: CachedSource<*>, isDue: Boolean, load: Loader?): Boolean =
        problemOf(cache, isDue, load) == null

    /** Without a [load] function the source is not in use and its answer is removed. */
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
        const val TAG = "InfoRepository"

        /** A little less than the period of the background work, so that each run asks again. */
        val WEATHER_MAX_AGE: Duration = Duration.ofMinutes(20)
        val TEXT_MAX_AGE: Duration = Duration.ofHours(6)
        val HOLIDAYS_MAX_AGE: Duration = Duration.ofDays(7)
        val PAUSE_AFTER_FAILURE = 1.minutes

        /** Forbidden and too many requests: asking again soon only prolongs the refusal. */
        val refusals = setOf(403, 429)
        val PAUSE_AFTER_REFUSAL = 3.hours
    }
}

private typealias Loader = suspend () -> String

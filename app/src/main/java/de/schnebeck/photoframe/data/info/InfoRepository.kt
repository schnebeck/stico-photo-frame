// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import android.util.Log
import de.schnebeck.photoframe.data.config.CredentialStore
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.info.Birthday
import de.schnebeck.photoframe.domain.info.DayPicture
import de.schnebeck.photoframe.domain.info.GermanState
import de.schnebeck.photoframe.domain.info.Holiday
import de.schnebeck.photoframe.domain.info.NewsReport
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.info.Quotes
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.system.TextLanguage
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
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
    val news: NewsReport? = null,
    /** Town the holidays apply to. */
    val town: String? = null,
) {
    /** Whether the page with quote and picture of the day has something to show. */
    val hasQuote: Boolean
        get() = quotes.isNotEmpty() || picture != null
}

/**
 * Weather, special days, headlines, quotes and picture of the day, each with the last good answer kept
 * for times without network.
 */
class InfoRepository(
    directory: File,
    private val fetcher: SourceFetcher,
    private val credentials: CredentialStore,
    private val settings: SettingsRepository,
    private val weatherSource: WeatherSource,
    private val birthdaySource: BirthdaySource,
    private val holidaySource: HolidaySource,
    private val newsSource: NewsSource,
    private val texts: TextLanguage,
) {
    private val mutex = Mutex()
    private val updater = SourceUpdater()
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
    private val news = CachedSource<NewsReport?>(File(directory, "news.json"), null, newsSource::parse)
    private val sources = listOf(weather, birthdays, ownQuotes, dailyQuote, picture, holidays, news)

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
        }.combine(news.value) { info, report -> info.copy(news = report) }

    /** Shows the stored answers right after the start. */
    suspend fun loadStored() = mutex.withLock {
        sources.forEach { it.loadStored() }
    }

    /**
     * Asks the sources whose answer is old, or all of them. Without a place there is no request for
     * weather and holidays, without the pages of the news and the quote none for their contents.
     * Returns false if a source did not answer.
     */
    suspend fun refresh(isForced: Boolean): Boolean = mutex.withLock {
        val account = credentials.current()
        val results = if (account == null) {
            pictures.clear()
            sources.map { updater.update(it, isDue = true, load = null) }
        } else {
            refresh(account, isForced)
        }
        results.all { it }
    }

    private suspend fun refresh(account: FrameCredentials, isForced: Boolean): List<Boolean> {
        val origins = settings.currentSources()
        val language = texts.code
        val ownSource = origins.quotesSource
        val loadQuotes: Loader? = ownSource?.let { source -> { fetcher.fetchText(source, account) } }
        val loadDaily: Loader? = if (ownSource == null) ({ loadQuote() }) else null
        val results = mutableListOf<Boolean>()
        val loadWeather: Loader? = origins.weatherPlace?.let { place -> { weatherSource.load(place, language) } }
        results += updater.update(weather, isForced || !weather.isYoungerThan(WEATHER_MAX_AGE), loadWeather)
        results += updater.update(birthdays, isForced || !birthdays.isYoungerThan(TEXT_MAX_AGE)) {
            birthdaySource.load(account, origins.birthdayIcsUrl)
        }
        results += updateHolidays(origins.weatherPlace, language)
        val interludes = settings.currentSettings().interludes
        results += updateNews(interludes.hasNews)
        if (interludes.hasQuote) {
            results += updater.update(ownQuotes, isForced || !ownQuotes.isYoungerThan(TEXT_MAX_AGE), loadQuotes)
            // Never forced: quote and picture stay the same all day
            results += updater.updateSparingly(dailyQuote, !dailyQuote.isFromToday(), loadDaily)
            results += updater.updateSparingly(picture, !picture.isFromToday()) {
                pictures.load(LocalDate.now(), language)
            }
        }
        return results
    }

    /** The quote stands alone on its page, so it may be in a language the texts do not have. */
    private suspend fun loadQuote(): String = QuoteService.load(fetcher, Locale.getDefault().language)

    /** Never forced: holidays change with the place only. Those of another place are not shown. */
    private suspend fun updateHolidays(place: WeatherPlace?, language: String): Boolean {
        if (place == null) {
            return updater.update(holidays, isDue = true, load = null)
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
        return updater.updateSparingly(holidays, !holidays.isYoungerThan(HOLIDAYS_MAX_AGE)) {
            holidaySource.load(place, LocalDate.now(), language)
        }
    }

    /** The state for the regional headlines comes with the holidays. A report that lacks a feed is due at once. */
    private suspend fun updateNews(isWanted: Boolean): Boolean {
        val state = holidays.value.value?.codes?.let(GermanState::of)
        val stored = news.value.value
        val isWhole = stored != null && stored.state == state && newsSource.isComplete(stored)
        val isDue = !isWhole || !news.isYoungerThan(NEWS_MAX_AGE)
        val load: Loader? = if (isWanted) ({ newsSource.load(state, stored, Instant.now()) }) else null
        return updater.updateSparingly(news, isDue, load)
    }

    private companion object {
        const val TAG = "InfoRepository"

        /** A little less than the period of the background work, so that each run asks again. */
        val WEATHER_MAX_AGE: Duration = Duration.ofMinutes(20)
        val TEXT_MAX_AGE: Duration = Duration.ofHours(6)
        val HOLIDAYS_MAX_AGE: Duration = Duration.ofDays(7)

        /** The feeds change every hour or two. */
        val NEWS_MAX_AGE: Duration = Duration.ofMinutes(50)
    }
}

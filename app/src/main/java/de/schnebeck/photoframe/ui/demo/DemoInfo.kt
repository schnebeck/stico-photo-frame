// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import android.content.Context
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.info.Birthday
import de.schnebeck.photoframe.domain.info.DayForecast
import de.schnebeck.photoframe.domain.info.DayPart
import de.schnebeck.photoframe.domain.info.GermanState
import de.schnebeck.photoframe.domain.info.Headline
import de.schnebeck.photoframe.domain.info.Holiday
import de.schnebeck.photoframe.domain.info.NewsGroup
import de.schnebeck.photoframe.domain.info.NewsReport
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.domain.info.NewsTopic
import de.schnebeck.photoframe.domain.info.PartForecast
import de.schnebeck.photoframe.domain.info.PressureTrend
import de.schnebeck.photoframe.domain.info.Quote
import de.schnebeck.photoframe.domain.info.WeatherKind
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.ui.common.SampleInfo
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZoneId

/** Invented weather, headlines, notes, birthdays and holidays around the current day. */
object DemoInfo {
    private val skies = listOf(
        WeatherKind.PARTLY_CLOUDY, WeatherKind.CLEAR, WeatherKind.RAIN, WeatherKind.SNOW, WeatherKind.CLOUDY,
    )

    /** Days from today on. The last two have just passed, so the calendar of the month still marks them. */
    private val birthdayDistances = listOf(3L, 11L, 24L, 58L, 97L, 163L, 241L, 352L, 357L)
    private val holidayDistances = listOf(-4L, 6L, 45L, 130L, 215L)

    /** The headlines of the texts are in this order. */
    private val newsGroups = listOf(
        Triple(NewsScope.HOME, NewsTopic.POLITICS, 2),
        Triple(NewsScope.HOME, NewsTopic.PEOPLE, 2),
        Triple(NewsScope.WORLD, NewsTopic.POLITICS, 2),
        Triple(NewsScope.WORLD, NewsTopic.PEOPLE, 2),
        Triple(NewsScope.REGION, NewsTopic.REGIONAL, 3),
    )
    private val NEWS_AGE = Duration.ofMinutes(50)
    private val NOTE_AGE = Duration.ofHours(3)
    private val NOTE_STEP = Duration.ofMinutes(95)

    /** Both notes that have been read came on the same day, so its leaf has a stack of them. */
    private const val READ_DAYS = 2L
    private val readTimes = listOf(LocalTime.of(9, 10), LocalTime.of(13, 40))

    private const val FIRST_AGE = 8
    private const val AGE_STEP = 11

    fun of(context: Context, now: LocalDateTime): SampleInfo {
        val today = now.toLocalDate()
        val town = context.getString(R.string.demo_town)
        val names = context.resources.getStringArray(R.array.demo_names)
        val info = FrameInfo(
            weather = weather(now),
            birthdays = birthdayDistances.mapIndexed { index, distance ->
                val date = today.plusDays(distance)
                val age = FIRST_AGE + index * AGE_STEP
                Birthday(names[index % names.size], MonthDay.from(date), date.year - age)
            },
            quotes = listOf(
                Quote(context.getString(R.string.demo_quote), context.getString(R.string.demo_quote_author)),
            ),
            holidays = holidayDistances.map {
                Holiday(today.plusDays(it), context.getString(R.string.demo_holiday))
            },
            news = news(context),
            town = town,
        )
        val readDay = today.minusDays(READ_DAYS)
        val read = notes(context).zip(readTimes) { note, time ->
            note.copy(receivedAt = readDay.atTime(time).atZone(ZoneId.systemDefault()).toInstant())
        }
        return SampleInfo(info, WeatherPlace(town), read)
    }

    fun notes(context: Context): List<FrameNote> {
        val senders = context.resources.getStringArray(R.array.demo_names)
        val texts = context.resources.getStringArray(R.array.demo_note_texts)
        return texts.mapIndexed { index, text ->
            val receivedAt = Instant.now().minus(NOTE_AGE).plus(NOTE_STEP.multipliedBy(index.toLong()))
            FrameNote(key = index.toString(), senders[index], text, receivedAt)
        }
    }

    private fun news(context: Context): NewsReport {
        val headlines = context.resources.getStringArray(R.array.demo_headlines).iterator()
        val source = context.getString(R.string.demo_news_source)
        val now = Instant.now()
        val groups = newsGroups.map { (scope, topic, count) ->
            NewsGroup(scope, topic, List(count) { Headline(headlines.next(), now.minus(NEWS_AGE).epochSecond, source) })
        }
        return NewsReport(groups, GermanState.SCHLESWIG_HOLSTEIN, now)
    }

    private fun weather(now: LocalDateTime) = WeatherReport(
        temperature = 21.0,
        minimum = 12.0,
        maximum = 24.0,
        kind = WeatherKind.PARTLY_CLOUDY,
        isDay = true,
        fetchedAt = Instant.now(),
        feelsLike = 22.0,
        humidity = 54.0,
        pressure = 1018.0,
        pressureTrend = PressureTrend.RISING,
        windSpeed = 12.0,
        windDirection = 225.0,
        days = skies.mapIndexed { index, kind -> day(now.toLocalDate().plusDays(index.toLong()), kind, index) },
        parts = parts(now),
    )

    private fun day(date: LocalDate, kind: WeatherKind, index: Int) = DayForecast(
        date = date,
        kind = kind,
        minimum = 12.0 - 2 * index,
        maximum = 24.0 - 3 * index,
        rainChance = if (kind.isWet) 80.0 else 10.0,
        sunrise = LocalTime.of(6, 12),
        sunset = LocalTime.of(20, 48),
    )

    private fun parts(now: LocalDateTime): List<PartForecast> = List(DayPart.entries.size + 1) { index ->
        val time = now.plusHours(index.toLong() * DayPart.HOURS)
        val part = DayPart.at(time.hour)
        val kind = if (part == DayPart.NIGHT) WeatherKind.CLOUDY else WeatherKind.PARTLY_CLOUDY
        PartForecast(time.toLocalDate(), part, kind, if (part == DayPart.NIGHT) 12.0 else 22.0, 10.0)
    }
}

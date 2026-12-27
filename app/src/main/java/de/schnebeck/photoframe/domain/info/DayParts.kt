// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Quarter of a day, as people speak of the weather. */
enum class DayPart {
    NIGHT,
    MORNING,
    AFTERNOON,
    EVENING,
    ;

    companion object {
        const val HOURS = 6

        fun at(hour: Int): DayPart = entries[hour / HOURS]
    }
}

data class HourForecast(
    val time: LocalDateTime,
    val temperature: Double,
    val kind: WeatherKind,
    /** Percent. */
    val rainChance: Double,
)

data class PartForecast(
    val date: LocalDate,
    val part: DayPart,
    val kind: WeatherKind,
    val temperature: Double,
    /** Percent. */
    val rainChance: Double,
) {
    val end: LocalDateTime
        get() = date.atStartOfDay().plusHours((part.ordinal + 1L) * DayPart.HOURS)

    /** Rain, snow or a thunderstorm is likely. */
    val isWet: Boolean
        get() = rainChance >= LIKELY && kind.isWet

    companion object {
        const val LIKELY = 50.0
    }
}

object DayParts {
    /** The last hour of a part is of no interest any more. */
    private val MIN_REST: Duration = Duration.ofHours(1)

    fun of(hours: List<HourForecast>): List<PartForecast> = hours
        .groupBy { it.time.toLocalDate() to DayPart.at(it.time.hour) }
        .map { (key, values) -> partOf(key.first, key.second, values) }

    /** The running part and those after it. */
    fun from(now: LocalDateTime, parts: List<PartForecast>): List<PartForecast> =
        parts.filter { Duration.between(now, it.end) >= MIN_REST }

    /** The night counts with its lowest temperature, the day with its highest. */
    private fun partOf(date: LocalDate, part: DayPart, hours: List<HourForecast>): PartForecast {
        val temperatures = hours.map { it.temperature }
        val rainChance = hours.maxOf { it.rainChance }
        return PartForecast(
            date = date,
            part = part,
            kind = kindOf(hours, rainChance),
            temperature = if (part == DayPart.NIGHT) temperatures.min() else temperatures.max(),
            rainChance = rainChance,
        )
    }

    /** Likely rain matters more than the sky most of the time. */
    private fun kindOf(hours: List<HourForecast>, rainChance: Double): WeatherKind {
        val kinds = hours.map { it.kind }
        val wet = kinds.filter { it.isWet }
        val relevant = if (rainChance >= PartForecast.LIKELY && wet.isNotEmpty()) wet else kinds
        return relevant.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: WeatherKind.CLOUDY
    }
}

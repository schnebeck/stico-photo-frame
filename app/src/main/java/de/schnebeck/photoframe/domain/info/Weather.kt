// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class WeatherKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDER,
    ;

    /** Something falls from the sky. */
    val isWet: Boolean
        get() = this == RAIN || this == SNOW || this == THUNDER

    companion object {
        /** Groups the WMO weather codes Open-Meteo reports. */
        fun ofCode(code: Int): WeatherKind = when (code) {
            0, 1 -> CLEAR
            2 -> PARTLY_CLOUDY
            45, 48 -> FOG
            in 51..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            in 95..99 -> THUNDER
            else -> CLOUDY
        }
    }
}

/** Movement of the air pressure within three hours. */
enum class PressureTrend {
    RISING,
    STEADY,
    FALLING,
    ;

    companion object {
        private const val NOTABLE_CHANGE = 1.0

        /** [change] in hectopascals. */
        fun of(change: Double): PressureTrend = when {
            change >= NOTABLE_CHANGE -> RISING
            change <= -NOTABLE_CHANGE -> FALLING
            else -> STEADY
        }
    }
}

data class DayForecast(
    val date: LocalDate,
    val kind: WeatherKind,
    val minimum: Double,
    val maximum: Double,
    /** Percent. */
    val rainChance: Double? = null,
    val sunrise: LocalTime? = null,
    val sunset: LocalTime? = null,
)

data class WeatherReport(
    val temperature: Double,
    val minimum: Double,
    val maximum: Double,
    val kind: WeatherKind,
    val isDay: Boolean,
    val fetchedAt: Instant,
    val feelsLike: Double? = null,
    /** Percent. */
    val humidity: Double? = null,
    /** Hectopascals at sea level. */
    val pressure: Double? = null,
    val pressureTrend: PressureTrend? = null,
    /** Kilometres per hour. */
    val windSpeed: Double? = null,
    /** Degrees; the direction the wind comes from. */
    val windDirection: Double? = null,
    /** Today and the days after it. */
    val days: List<DayForecast> = emptyList(),
    /** The parts of the day from the running one on. */
    val parts: List<PartForecast> = emptyList(),
) {
    /** An old report says nothing about the current weather and is not shown. */
    fun isCurrent(now: Instant): Boolean = Duration.between(fetchedAt, now) < MAX_AGE

    private companion object {
        val MAX_AGE: Duration = Duration.ofHours(3)
    }
}

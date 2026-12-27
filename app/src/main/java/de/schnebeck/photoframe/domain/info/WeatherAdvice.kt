// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

/** What the weather of the next hours means for someone who goes out. */
enum class WeatherAdvice {
    THUNDER,
    SNOW,
    RAIN,
    FROST,
    HEAT,
    DRY,
    ;

    companion object {
        private const val FREEZING = 0.0
        private const val HOT = 30.0

        /** The most important advice for the weather [now] and [parts], the parts of the day that are shown. */
        fun of(now: WeatherKind, parts: List<PartForecast>): WeatherAdvice {
            val wet = parts.filter { it.isWet }.map { it.kind } + listOf(now).filter { it.isWet }
            return when {
                WeatherKind.THUNDER in wet -> THUNDER
                WeatherKind.SNOW in wet -> SNOW
                WeatherKind.RAIN in wet -> RAIN
                parts.any { it.temperature <= FREEZING } -> FROST
                parts.any { it.temperature >= HOT } -> HEAT
                else -> DRY
            }
        }
    }
}

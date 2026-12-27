// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.info

import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.domain.info.DayForecast
import de.schnebeck.photoframe.domain.info.DayParts
import de.schnebeck.photoframe.domain.info.HourForecast
import de.schnebeck.photoframe.domain.info.PressureTrend
import de.schnebeck.photoframe.domain.info.WeatherKind
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.domain.model.GeoPoint
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Address and answer format of the free Open-Meteo forecast service. */
object OpenMeteo {
    private const val DAYS = 6

    /** The hourly values start so many hours ago, which shows the trend of the air pressure. */
    private const val TREND_HOURS = 3
    private const val CURRENT = "temperature_2m,apparent_temperature,relative_humidity_2m,is_day,weather_code," +
        "pressure_msl,wind_speed_10m,wind_direction_10m"
    private const val DAILY = "weather_code,temperature_2m_max,temperature_2m_min," +
        "precipitation_probability_max,sunrise,sunset"
    private const val HOURLY = "pressure_msl,temperature_2m,weather_code,precipitation_probability"

    /** Enough for the running part of the day and the three after it. */
    private const val HOURS_AHEAD = 24
    private val json = Json { ignoreUnknownKeys = true }

    /** Two decimals, about one kilometre, are exact enough and do not reveal the address. */
    fun urlFor(place: GeoPoint): String {
        val latitude = String.format(Locale.ROOT, "%.2f", place.latitude)
        val longitude = String.format(Locale.ROOT, "%.2f", place.longitude)
        return "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
            "&current=$CURRENT&daily=$DAILY&hourly=$HOURLY" +
            "&timezone=auto&forecast_days=$DAYS&past_hours=$TREND_HOURS&forecast_hours=$HOURS_AHEAD"
    }

    fun parse(text: String, fetchedAt: Instant): WeatherReport {
        val forecast = try {
            json.decodeFromString<Forecast>(text)
        } catch (e: SerializationException) {
            throw MalformedResponseException("Unexpected weather answer: ${e.message}")
        }
        val (days, hours) = try {
            forecast.daily.toDays() to forecast.hourly?.toHours().orEmpty()
        } catch (e: DateTimeException) {
            throw MalformedResponseException("Unexpected date in the weather answer: ${e.message}")
        }
        val today = days.firstOrNull() ?: throw MalformedResponseException("Weather answer without daily values")
        val current = forecast.current
        return WeatherReport(
            temperature = current.temperature,
            minimum = today.minimum,
            maximum = today.maximum,
            kind = WeatherKind.ofCode(current.code),
            isDay = current.isDay != 0,
            fetchedAt = fetchedAt,
            feelsLike = current.feelsLike,
            humidity = current.humidity,
            pressure = current.pressure,
            pressureTrend = trendOf(forecast.hourly?.pressure?.firstOrNull(), current.pressure),
            windSpeed = current.windSpeed,
            windDirection = current.windDirection,
            days = days,
            parts = DayParts.of(hours),
        )
    }

    /** Leaves out the hours before the current one and those with gaps. */
    private fun Hourly.toHours(): List<HourForecast> = times.indices.drop(TREND_HOURS).mapNotNull { index ->
        val temperature = temperature.getOrNull(index)
        val code = codes.getOrNull(index)
        if (temperature == null || code == null) {
            null
        } else {
            HourForecast(
                time = LocalDateTime.parse(times[index]),
                temperature = temperature,
                kind = WeatherKind.ofCode(code),
                rainChance = rainChance.getOrNull(index) ?: 0.0,
            )
        }
    }

    private fun trendOf(before: Double?, now: Double?): PressureTrend? =
        if (before == null || now == null) null else PressureTrend.of(now - before)

    /** Leaves out days with gaps in their main values. */
    private fun Daily.toDays(): List<DayForecast> = dates.indices.mapNotNull { index ->
        val maximum = maximum.getOrNull(index)
        val minimum = minimum.getOrNull(index)
        if (maximum == null || minimum == null) {
            null
        } else {
            DayForecast(
                date = LocalDate.parse(dates[index]),
                kind = codes.getOrNull(index)?.let(WeatherKind::ofCode) ?: WeatherKind.CLOUDY,
                minimum = minimum,
                maximum = maximum,
                rainChance = rainChance.getOrNull(index),
                sunrise = sunrise.getOrNull(index)?.let { LocalDateTime.parse(it).toLocalTime() },
                sunset = sunset.getOrNull(index)?.let { LocalDateTime.parse(it).toLocalTime() },
            )
        }
    }

    @Serializable
    private data class Forecast(val current: Current, val daily: Daily, val hourly: Hourly? = null)

    @Serializable
    private data class Current(
        @SerialName("temperature_2m") val temperature: Double,
        @SerialName("weather_code") val code: Int,
        @SerialName("is_day") val isDay: Int = 1,
        @SerialName("apparent_temperature") val feelsLike: Double? = null,
        @SerialName("relative_humidity_2m") val humidity: Double? = null,
        @SerialName("pressure_msl") val pressure: Double? = null,
        @SerialName("wind_speed_10m") val windSpeed: Double? = null,
        @SerialName("wind_direction_10m") val windDirection: Double? = null,
    )

    @Serializable
    private data class Hourly(
        @SerialName("time") val times: List<String> = emptyList(),
        @SerialName("pressure_msl") val pressure: List<Double?> = emptyList(),
        @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
        @SerialName("weather_code") val codes: List<Int?> = emptyList(),
        @SerialName("precipitation_probability") val rainChance: List<Double?> = emptyList(),
    )

    @Serializable
    private data class Daily(
        @SerialName("time") val dates: List<String>,
        @SerialName("temperature_2m_max") val maximum: List<Double?>,
        @SerialName("temperature_2m_min") val minimum: List<Double?>,
        @SerialName("weather_code") val codes: List<Int?> = emptyList(),
        @SerialName("precipitation_probability_max") val rainChance: List<Double?> = emptyList(),
        val sunrise: List<String?> = emptyList(),
        val sunset: List<String?> = emptyList(),
    )
}

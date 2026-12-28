// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.DayForecast
import de.schnebeck.photoframe.domain.info.DayPart
import de.schnebeck.photoframe.domain.info.DayParts
import de.schnebeck.photoframe.domain.info.PartForecast
import de.schnebeck.photoframe.domain.info.WeatherAdvice
import de.schnebeck.photoframe.domain.info.WeatherKind
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.overlay.degrees
import de.schnebeck.photoframe.ui.overlay.weatherIcon
import de.schnebeck.photoframe.ui.overlay.weatherName
import de.schnebeck.photoframe.ui.station.StationColors
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** Parts of the day that count for the advice. */
const val SHOWN_PARTS = 3

/** The weather now, one sentence of advice and the next parts of the day. */
@Composable
fun WeatherToday(report: WeatherReport, placeName: String?, now: LocalDateTime, style: PageStyle) {
    val parts = remember(report, now) { DayParts.from(now, report.parts).take(SHOWN_PARTS) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        val title = placeName
            ?.let { stringResource(R.string.weather_now_in, it) }
            ?: stringResource(R.string.weather_now)
        Text(title, style = style.body.copy(color = style.colors.muted))
        if (style.isWide) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(style.padding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkyAndTemperature(report, style)
                Column(Modifier.weight(1f)) { SkyAndAdvice(report, parts, style) }
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkyAndTemperature(report, style)
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                SkyAndAdvice(report, parts, style)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
            parts.forEach { PartColumn(it, now.toLocalDate(), style, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun SkyAndTemperature(report: WeatherReport, style: PageStyle) {
    SkyIcon(report.kind, report.isDay, style.hugeIcon)
    Text(degrees(report.temperature), style = style.temperature.copy(color = StationColors.Temperature))
}

@Composable
private fun SkyAndAdvice(report: WeatherReport, parts: List<PartForecast>, style: PageStyle) {
    Text(stringResource(weatherName(report.kind)), style = style.number)
    if (parts.isNotEmpty()) {
        Text(stringResource(WeatherAdvice.of(report.kind, parts).textId()), style = style.tile)
    }
}

@Composable
private fun PartColumn(part: PartForecast, today: LocalDate, style: PageStyle, modifier: Modifier) {
    val names = stringArrayResource(if (part.date == today) R.array.parts_today else R.array.parts_tomorrow)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(names[part.part.ordinal], style = style.tileHint.copy(textAlign = TextAlign.Center), maxLines = 1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(style.gap / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The columns are narrow in portrait format, and the temperature may have a sign and two digits
            val size = if (style.isWide) style.largeIcon else style.icon
            SkyIcon(part.kind, isDay = part.part != DayPart.NIGHT, size)
            Text(degrees(part.temperature), style = style.number, maxLines = 1, softWrap = false)
        }
        RainText(part.rainChance, style)
    }
}

/** The days after today with their full names. */
@Composable
fun WeatherNextDays(days: List<DayForecast>, today: LocalDate, style: PageStyle) {
    val coming = days.filter { it.date > today }
    if (style.isWide) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
            coming.forEach { day ->
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DayValues(day, today, style, Modifier)
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            coming.forEach { day ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DayValues(day, today, style, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DayValues(day: DayForecast, today: LocalDate, style: PageStyle, modifier: Modifier) {
    val isTomorrow = day.date == today.plusDays(1)
    val weekday = rememberClockFormats().weekday.format(day.date)
    val name = if (isTomorrow) stringResource(R.string.weather_tomorrow) else weekday
    Text(name, modifier, style = style.button, maxLines = 1)
    Box(modifier, contentAlignment = Alignment.Center) { SkyIcon(day.kind, isDay = true, style.largeIcon) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(degrees(day.maximum), style = style.number.copy(color = StationColors.Warm))
        Text(stringResource(R.string.weather_night, degrees(day.minimum)), style = style.hint)
    }
    Box(modifier, contentAlignment = Alignment.Center) { RainText(day.rainChance ?: 0.0, style) }
}

@Composable
private fun RainText(chance: Double, style: PageStyle) {
    val text = stringResource(R.string.weather_rain_percent, chance.roundToInt())
    Text(text, style = style.tileHint.copy(color = StationColors.Water), maxLines = 1)
}

@Composable
private fun SkyIcon(kind: WeatherKind, isDay: Boolean, size: Dp) {
    Icon(
        painter = painterResource(weatherIcon(kind, isDay)),
        contentDescription = stringResource(weatherName(kind)),
        modifier = Modifier.size(size),
        tint = skyColor(kind, isDay),
    )
}

@StringRes
fun WeatherAdvice.textId(): Int = when (this) {
    WeatherAdvice.THUNDER -> R.string.advice_thunder
    WeatherAdvice.SNOW -> R.string.advice_snow
    WeatherAdvice.RAIN -> R.string.advice_rain
    WeatherAdvice.FROST -> R.string.advice_frost
    WeatherAdvice.HEAT -> R.string.advice_heat
    WeatherAdvice.DRY -> R.string.advice_dry
}

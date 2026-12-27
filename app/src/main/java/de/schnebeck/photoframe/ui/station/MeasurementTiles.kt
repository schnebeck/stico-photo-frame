// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.station

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.PressureTrend
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import kotlin.math.roundToInt

private const val FULL_CIRCLE = 360f
private const val TILES = 6
private const val WIDE_COLUMNS = 3
private const val TALL_COLUMNS = 2

/** Ground of a group of values. */
@Composable
fun StationTile(style: StationStyle, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.background(StationColors.Tile, style.tileShape).padding(style.tilePadding),
        verticalArrangement = Arrangement.SpaceBetween,
        content = content,
    )
}

/** Humidity, air pressure, wind, rain and sun; a missing value shows a dash. */
@Composable
fun MeasurementTiles(report: WeatherReport, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val columns = if (maxWidth > maxHeight) WIDE_COLUMNS else TALL_COLUMNS
        val rows = TILES / columns
        val style = remember(maxWidth, maxHeight) { StationStyle.of(maxWidth / columns, maxHeight / rows) }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap)) {
            measurements(report, style).chunked(columns).forEach { tiles ->
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
                    tiles.forEach { tile -> tile() }
                }
            }
        }
    }
}

private fun measurements(report: WeatherReport, style: StationStyle): List<@Composable RowScope.() -> Unit> = listOf(
    {
        val humidity = report.humidity?.let { stringResource(R.string.weather_percent, it.roundToInt()) }
        Measurement(stringResource(R.string.weather_humidity), humidity, StationColors.Water, style)
    },
    {
        val pressure = report.pressure?.let { stringResource(R.string.weather_pressure_value, it.roundToInt()) }
        Measurement(stringResource(R.string.weather_pressure), pressure, StationColors.Pressure, style) {
            report.pressureTrend?.let { Text(stringResource(trendText(it)), style = style.label) }
        }
    },
    {
        val speed = report.windSpeed?.let { stringResource(R.string.weather_speed, it.roundToInt()) }
        Measurement(stringResource(R.string.weather_wind), speed, StationColors.Wind, style) {
            report.windDirection?.let { WindDirection(it, style) }
        }
    },
    {
        val chance = report.days.firstOrNull()?.rainChance
        val rain = chance?.let { stringResource(R.string.weather_percent, it.roundToInt()) }
        Measurement(stringResource(R.string.weather_rain_chance), rain, StationColors.Water, style)
    },
    {
        val sunrise = report.days.firstOrNull()?.sunrise?.let(rememberClockFormats().time::format)
        Measurement(stringResource(R.string.weather_sunrise), sunrise, StationColors.Sun, style)
    },
    {
        val sunset = report.days.firstOrNull()?.sunset?.let(rememberClockFormats().time::format)
        Measurement(stringResource(R.string.weather_sunset), sunset, StationColors.Sun, style)
    },
)

@Composable
private fun RowScope.Measurement(
    label: String,
    value: String?,
    color: Color,
    style: StationStyle,
    detail: @Composable () -> Unit = {},
) {
    StationTile(style, Modifier.weight(1f).fillMaxHeight()) {
        Text(label, style = style.label, maxLines = 1)
        Text(value ?: stringResource(R.string.weather_no_value), style = style.value.copy(color = color), maxLines = 1)
        detail()
    }
}

/** The arrow points to where the wind blows, the letters name where it comes from. */
@Composable
private fun WindDirection(degrees: Double, style: StationStyle) {
    val names = stringArrayResource(R.array.wind_directions)
    val sector = FULL_CIRCLE / names.size
    val index = Math.floorMod((degrees / sector).roundToInt(), names.size)
    Row(
        horizontalArrangement = Arrangement.spacedBy(style.gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(R.drawable.ic_wind_direction, style, Modifier.rotate(degrees.toFloat() + FULL_CIRCLE / 2))
        Text(names[index], style = style.label)
    }
}

@Composable
private fun Symbol(@DrawableRes icon: Int, style: StationStyle, modifier: Modifier) {
    Icon(painterResource(icon), null, modifier.size(style.smallIcon), StationColors.Wind)
}

private fun trendText(trend: PressureTrend): Int = when (trend) {
    PressureTrend.RISING -> R.string.weather_rising
    PressureTrend.STEADY -> R.string.weather_steady
    PressureTrend.FALLING -> R.string.weather_falling
}

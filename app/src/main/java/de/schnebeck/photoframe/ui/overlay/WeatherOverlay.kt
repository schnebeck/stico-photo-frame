// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.WeatherKind
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.ui.common.LocalFrameTouch
import de.schnebeck.photoframe.ui.common.opens
import kotlin.math.roundToInt

/** Sky and temperature in the size of the clock; everything else is on the page of the weather. */
@Composable
fun WeatherOverlay(report: WeatherReport, style: OverlayStyle, modifier: Modifier = Modifier) {
    val touch = LocalFrameTouch.current
    Column(
        modifier.opens(stringResource(R.string.touch_weather), touch::showWeather),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(style.spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(weatherIcon(report.kind, report.isDay)),
                contentDescription = null,
                modifier = Modifier.size(style.iconSize),
                tint = style.ink.text,
            )
            OverlayText(degrees(report.temperature), style.primary)
        }
        OverlayText(stringResource(weatherName(report.kind)), style.secondary)
    }
}

@Composable
fun degrees(value: Double): String = stringResource(R.string.overlay_degrees, value.roundToInt())

@DrawableRes
fun weatherIcon(kind: WeatherKind, isDay: Boolean): Int = when (kind) {
    WeatherKind.CLEAR -> if (isDay) R.drawable.ic_weather_clear_day else R.drawable.ic_weather_clear_night
    WeatherKind.PARTLY_CLOUDY -> CoreR.drawable.ic_weather_partly_cloudy
    WeatherKind.CLOUDY -> R.drawable.ic_weather_cloudy
    WeatherKind.FOG -> R.drawable.ic_weather_fog
    WeatherKind.RAIN -> R.drawable.ic_weather_rain
    WeatherKind.SNOW -> R.drawable.ic_weather_snow
    WeatherKind.THUNDER -> R.drawable.ic_weather_thunder
}

@StringRes
fun weatherName(kind: WeatherKind): Int = when (kind) {
    WeatherKind.CLEAR -> R.string.weather_clear
    WeatherKind.PARTLY_CLOUDY -> R.string.weather_partly_cloudy
    WeatherKind.CLOUDY -> R.string.weather_cloudy
    WeatherKind.FOG -> R.string.weather_fog
    WeatherKind.RAIN -> R.string.weather_rain
    WeatherKind.SNOW -> R.string.weather_snow
    WeatherKind.THUNDER -> R.string.weather_thunder
}

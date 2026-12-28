// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.WeatherKind
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.ui.common.beside
import de.schnebeck.photoframe.ui.station.MeasurementTiles
import de.schnebeck.photoframe.ui.station.StationColors
import java.time.Instant
import java.time.LocalDateTime

enum class WeatherTab(val title: Int) {
    TODAY(R.string.weather_today),
    NEXT_DAYS(R.string.weather_next_days),
    MEASUREMENTS(R.string.weather_measurements),
}

/** The weather in three steps: what matters now, the next days, and the values of a weather station. */
@Composable
fun WeatherPage(
    report: WeatherReport?,
    hasPlace: Boolean,
    placeName: String?,
    now: LocalDateTime,
    onClose: () -> Unit,
    firstTab: WeatherTab = WeatherTab.TODAY,
) {
    var tab by remember { mutableStateOf(firstTab) }
    val current = report?.takeIf { it.isCurrent(Instant.now()) }
    PageLayout(
        colors = PageColors.Station,
        onClose = onClose,
        buttons = { style ->
            if (current != null) {
                WeatherTab.entries.forEach { choice ->
                    val look = if (choice == tab) ButtonLook.SELECTED else ButtonLook.PLAIN
                    BigButton(stringResource(choice.title), style, { tab = choice }, Modifier.weight(1f), look = look)
                }
            }
        },
        onSwipe = { swipe -> current != null && WeatherTab.entries.beside(tab, swipe)?.also { tab = it } != null },
    ) { style ->
        when {
            current == null -> NoWeather(hasPlace, style)
            tab == WeatherTab.TODAY -> WeatherToday(current, placeName, now, style)
            tab == WeatherTab.NEXT_DAYS -> WeatherNextDays(current.days, now.toLocalDate(), style)
            else -> Measurements(current, style)
        }
    }
}

@Composable
private fun NoWeather(hasPlace: Boolean, style: PageStyle) {
    val hint = if (hasPlace) R.string.weather_no_report else R.string.weather_no_place
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(hint), style = style.body.copy(textAlign = TextAlign.Center))
    }
}

@Composable
private fun Measurements(report: WeatherReport, style: PageStyle) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap / 2)) {
        MeasurementTiles(report, Modifier.fillMaxWidth().weight(1f))
        Text(
            text = stringResource(R.string.weather_source),
            modifier = Modifier.align(Alignment.End),
            style = style.source.copy(color = style.colors.muted),
        )
    }
}

/** Colour of the symbol for the sky. */
fun skyColor(kind: WeatherKind, isDay: Boolean): Color = when (kind) {
    WeatherKind.CLEAR, WeatherKind.PARTLY_CLOUDY -> if (isDay) StationColors.Sun else StationColors.Pressure
    WeatherKind.CLOUDY, WeatherKind.FOG -> StationColors.Label
    WeatherKind.RAIN -> StationColors.Water
    WeatherKind.SNOW -> Color.White
    WeatherKind.THUNDER -> StationColors.Temperature
}

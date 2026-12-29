// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.runtime.Composable
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import de.schnebeck.photoframe.ui.common.rememberSpecialDays
import de.schnebeck.photoframe.ui.overlay.rememberFrameInfo
import de.schnebeck.photoframe.ui.overlay.rememberReadNotes
import de.schnebeck.photoframe.ui.overlay.rememberWeatherPlace
import java.time.Instant

/** Whether there are headlines that are recent enough to be shown. */
fun FrameInfo.hasHeadlines(): Boolean = news?.scopes(Instant.now())?.isNotEmpty() == true

/** Pages with weather, headlines, birthdays and holidays. */
@Composable
fun InformationPage(
    page: FramePage,
    hasPhotos: Boolean,
    settings: FrameSettings,
    colors: PageColors,
    actions: FrameActions,
) {
    val info = rememberFrameInfo()
    val place = rememberWeatherPlace()
    val now = rememberCurrentMinute()
    val today = now.toLocalDate()
    val days = rememberSpecialDays(info, rememberReadNotes(), today)
    when (page) {
        FramePage.Overview -> {
            val content = OverviewContent(
                now = now,
                weather = info.weather?.takeIf { it.isCurrent(Instant.now()) },
                hasPlace = place != null,
                days = days,
                hasPhotos = hasPhotos,
                hasQuote = settings.interludes.hasQuote && info.hasQuote,
                hasNews = settings.interludes.hasNews && info.hasHeadlines(),
            )
            OverviewPage(content, colors, actions)
        }
        FramePage.Weather -> {
            val name = place?.name?.ifEmpty { null } ?: info.town
            WeatherPage(info.weather, place != null, name, now, actions::close)
        }
        is FramePage.News -> NewsPage(info.news, now, colors, actions::close, page.first)
        is FramePage.Day ->
            DayPage(page.date, days, now, colors, { actions.open(FramePage.Day(it)) }, actions::close)
        else -> AgendaPage(days, colors, actions::close)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.info.AgendaColumns
import de.schnebeck.photoframe.domain.info.AgendaRow
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.common.shortName

private const val WIDE_COLUMNS = 2

/** Width of day and weekday compared with the height of a line. */
private const val DATE_SHARE = 2f

enum class AgendaTab(val title: Int, val icon: Int, val empty: Int) {
    BIRTHDAYS(R.string.agenda_birthdays, R.drawable.ic_cake, R.string.agenda_no_birthdays),
    HOLIDAYS(R.string.agenda_holidays, CoreR.drawable.ic_calendar, R.string.agenda_no_holidays),
}

/** Birthdays and holidays of the coming twelve months in large letters, page by page. */
@Composable
fun AgendaPage(
    days: SpecialDays,
    colors: PageColors,
    onClose: () -> Unit,
    firstTab: AgendaTab = AgendaTab.BIRTHDAYS,
) {
    var tab by remember { mutableStateOf(firstTab) }
    var page by remember(tab) { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(1) }
    val months = remember(days, tab) {
        if (tab == AgendaTab.BIRTHDAYS) days.birthdayAgenda() else days.holidayAgenda()
    }
    PageLayout(
        colors = colors,
        onClose = onClose,
        buttons = { style ->
            val other = AgendaTab.entries.first { it != tab }
            BigButton(stringResource(other.title), style, { tab = other }, Modifier.weight(1f), other.icon)
            PagingButton(R.string.page_previous, page > 0, style) { page-- }
            PagingButton(R.string.page_next, page < pageCount - 1, style) { page++ }
        },
    ) { style ->
        if (months.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(tab.empty), style = style.body)
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap)) {
                AgendaTitle(tab, page, pageCount, style)
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val rows = (maxHeight / style.listRow).toInt().coerceAtLeast(AgendaColumns.MIN_ROWS)
                    val columnCount = if (style.isWide) WIDE_COLUMNS else 1
                    val pages = remember(months, rows, columnCount) {
                        AgendaColumns.divide(months, rows).chunked(columnCount)
                    }
                    LaunchedEffect(pages) { pageCount = pages.size }
                    AgendaSheet(pages[page.coerceIn(pages.indices)], columnCount, style)
                }
            }
        }
    }
}

/** Only there if it leads somewhere; its place stays free, so that no other button moves below the finger. */
@Composable
private fun RowScope.PagingButton(label: Int, isUsable: Boolean, style: PageStyle, onClick: () -> Unit) {
    if (isUsable) {
        BigButton(stringResource(label), style, onClick, Modifier.weight(1f))
    } else {
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun AgendaTitle(tab: AgendaTab, page: Int, pageCount: Int, style: PageStyle) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(tab.title), style = style.title)
        if (pageCount > 1) {
            Text(stringResource(R.string.page_number, page + 1, pageCount), style = style.body)
        }
    }
}

@Composable
private fun AgendaSheet(columns: List<List<AgendaRow>>, columnCount: Int, style: PageStyle) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(style.padding * 2)) {
        columns.forEach { rows ->
            Column(Modifier.weight(1f)) {
                rows.forEach { AgendaLine(it, style, style.listRow) }
            }
        }
        repeat(columnCount - columns.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun AgendaLine(row: AgendaRow, style: PageStyle, height: Dp) {
    val formats = rememberClockFormats()
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically) {
        when (row) {
            is AgendaRow.Heading ->
                Text(formats.month.format(row.month), style = style.body.copy(color = style.colors.red), maxLines = 1)
            is AgendaRow.Item -> {
                val entry = row.entry
                val weekday = shortName(entry.date.dayOfWeek, locale)
                Text(
                    text = stringResource(R.string.agenda_date, weekday, entry.date.dayOfMonth),
                    modifier = Modifier.width(height * DATE_SHARE),
                    style = style.body.copy(color = style.colors.muted),
                    maxLines = 1,
                )
                val age = entry.age
                val name = if (age == null) entry.name else stringResource(R.string.birthday_turns, entry.name, age)
                Text(name, style = style.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

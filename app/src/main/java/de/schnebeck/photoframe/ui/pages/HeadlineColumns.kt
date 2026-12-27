// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.Headline
import de.schnebeck.photoframe.domain.info.NewsGroup
import de.schnebeck.photoframe.domain.info.NewsTopic
import de.schnebeck.photoframe.ui.common.fittingStyle
import de.schnebeck.photoframe.ui.common.heightOf
import de.schnebeck.photoframe.ui.common.lineHeightOf
import de.schnebeck.photoframe.ui.common.momentText
import java.time.Instant
import java.time.LocalDateTime
import kotlin.math.ceil

private const val WIDE_COLUMNS = 2

/** A heading or a headline. */
private sealed interface NewsLine {
    data class Heading(val text: String) : NewsLine

    data class Report(val headline: Headline) : NewsLine
}

/** Headlines side by side, on a display in portrait format one below the other, as large as they fit. */
@Composable
fun HeadlineColumns(groups: List<NewsGroup>, now: LocalDateTime, style: PageStyle, modifier: Modifier) {
    val columns = columnsOf(groups, style.isWide)
    if (columns.isEmpty()) {
        return
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val space = style.padding * 2
    BoxWithConstraints(modifier) {
        val letters = remember(columns, maxWidth, maxHeight, style, density) {
            with(density) {
                val width = ((maxWidth - space * (columns.size - 1)) / columns.size).roundToPx()
                fittingStyle(style.headlines, maxHeight.roundToPx()) { size ->
                    columns.maxOf { lines ->
                        lines.sumOf { line ->
                            when (line) {
                                is NewsLine.Heading -> measurer.lineHeightOf(style.body)
                                is NewsLine.Report -> measurer.heightOf(line.headline.text, size, width) +
                                    measurer.lineHeightOf(style.hint)
                            }
                        } + (style.gap * (lines.size - 1)).roundToPx()
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(space)) {
            columns.forEach { lines -> NewsColumn(lines, letters, now, style, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun NewsColumn(
    lines: List<NewsLine>,
    letters: TextStyle,
    now: LocalDateTime,
    style: PageStyle,
    modifier: Modifier,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(style.gap)) {
    lines.forEach { line ->
        when (line) {
            is NewsLine.Heading -> Text(line.text, style = style.body.copy(color = style.colors.red), maxLines = 1)
            is NewsLine.Report -> Column {
                val published = Instant.ofEpochSecond(line.headline.publishedAt)
                Text(line.headline.text, style = letters)
                Text(momentText(published, now), style = style.hint.copy(color = style.colors.muted), maxLines = 1)
            }
        }
    }
}

/** Each subject has a column; the headlines of the region need no heading and share the columns. */
@Composable
private fun columnsOf(groups: List<NewsGroup>, isWide: Boolean): List<List<NewsLine>> {
    val politics = stringResource(R.string.news_politics)
    val people = stringResource(R.string.news_people)
    return remember(groups, isWide, politics, people) {
        val columns = groups.flatMap { group ->
            val reports = group.headlines.map(NewsLine::Report)
            when (group.topic) {
                NewsTopic.POLITICS -> listOf(listOf(NewsLine.Heading(politics)) + reports)
                NewsTopic.PEOPLE -> listOf(listOf(NewsLine.Heading(people)) + reports)
                NewsTopic.REGIONAL -> reports.chunked(ceil(reports.size / WIDE_COLUMNS.toFloat()).toInt())
            }
        }
        if (isWide) columns else listOf(columns.flatten()).filter { it.isNotEmpty() }
    }
}

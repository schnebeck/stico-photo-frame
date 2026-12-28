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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.GermanState
import de.schnebeck.photoframe.domain.info.NewsReport
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.ui.common.beside
import de.schnebeck.photoframe.ui.common.momentText
import java.time.Instant
import java.time.LocalDateTime

/** Number of buttons that no longer fit side by side in equal widths on a display in portrait format. */
private const val CROWDED = 4

/** Allows a new line where it stands, without being visible. */
private const val LINE_END = "\u200B"
private val wordEnds = Regex("(?<=[ $LINE_END])")

/** The most important headlines, one page for each scope. */
@Composable
fun NewsPage(
    report: NewsReport?,
    now: LocalDateTime,
    colors: PageColors,
    onClose: () -> Unit,
    first: NewsScope = NewsScope.HOME,
) {
    var chosen by remember { mutableStateOf(first) }
    val scopes = remember(report, now) { report?.scopes(Instant.now()).orEmpty() }
    val shown = chosen.takeIf { it in scopes } ?: scopes.firstOrNull()
    PageLayout(
        colors = colors,
        onClose = onClose,
        buttons = { style ->
            val names = scopes.map { scopeName(it, report?.state) }
            val shares = sharesOf(names, style)
            scopes.forEachIndexed { index, scope ->
                val look = if (scope == shown) ButtonLook.SELECTED else ButtonLook.PLAIN
                BigButton(names[index], style, { chosen = scope }, Modifier.weight(shares[index]), look = look)
            }
        },
        onSwipe = { swipe -> shown?.let { scopes.beside(it, swipe) }?.also { chosen = it } != null },
    ) { style ->
        if (report == null || shown == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.news_none), style = style.body.copy(textAlign = TextAlign.Center))
            }
        } else {
            NewsSheet(report, shown, now, style)
        }
    }
}

/** Buttons are equally wide; where that is too narrow, long words get more of the row. */
@Composable
private fun sharesOf(names: List<String>, style: PageStyle): List<Float> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(names, style, density) {
        if (style.isWide || names.size < CROWDED) {
            names.map { 1f }
        } else {
            val margin = with(density) { style.gap.toPx() }
            names.map { name ->
                val longest = name.split(wordEnds).maxOf { measurer.measure(it, style.button).size.width }
                longest + margin
            }
        }
    }
}

@Composable
private fun NewsSheet(report: NewsReport, scope: NewsScope, now: LocalDateTime, style: PageStyle) {
    val groups = remember(report, scope, now) { report.page(scope, Instant.now()) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(style.gap)) {
        Text(scopeTitle(scope, report.state), style = style.title)
        HeadlineColumns(groups, now, style, Modifier.fillMaxWidth().weight(1f))
        val sources = groups.flatMap { it.headlines }.map { it.source }.distinct()
        Text(
            text = stringResource(R.string.news_source, sources.joinToString(), momentText(report.fetchedAt, now)),
            modifier = Modifier.align(Alignment.End),
            style = style.source.copy(color = style.colors.muted),
            maxLines = 1,
        )
    }
}

@Composable
private fun scopeName(scope: NewsScope, state: GermanState?): String = when (scope) {
    NewsScope.HOME -> stringResource(R.string.news_home)
    NewsScope.WORLD -> stringResource(R.string.news_world)
    NewsScope.PEOPLE -> stringResource(R.string.news_people)
    NewsScope.REGION ->
        // Android does not begin a new line after a hyphen by itself
        if (state == null) "" else stringArrayResource(R.array.german_states)[state.ordinal].replace("-", "-$LINE_END")
}

@Composable
private fun scopeTitle(scope: NewsScope, state: GermanState?): String = when {
    scope == NewsScope.HOME -> stringResource(R.string.news_home_title)
    scope == NewsScope.WORLD -> stringResource(R.string.news_world_title)
    scope == NewsScope.PEOPLE -> stringResource(R.string.news_people_title)
    // The only state whose name needs an article in German
    state == GermanState.SAARLAND -> stringResource(R.string.news_saarland_title)
    else -> stringResource(R.string.news_region_title, scopeName(scope, state))
}

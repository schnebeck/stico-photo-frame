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
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.info.GermanState
import de.schnebeck.photoframe.domain.info.NewsReport
import de.schnebeck.photoframe.domain.info.NewsScope
import de.schnebeck.photoframe.ui.common.momentText
import java.time.Instant
import java.time.LocalDateTime

/** The most important headlines, one page each for the country, the world and the region. */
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
            scopes.forEach { scope ->
                val look = if (scope == shown) ButtonLook.SELECTED else ButtonLook.PLAIN
                val name = scopeName(scope, report?.state)
                BigButton(name, style, { chosen = scope }, Modifier.weight(1f), look = look)
            }
        },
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
    NewsScope.REGION ->
        if (state == null) "" else stringArrayResource(R.array.german_states)[state.ordinal]
}

@Composable
private fun scopeTitle(scope: NewsScope, state: GermanState?): String = when {
    scope == NewsScope.HOME -> stringResource(R.string.news_home_title)
    scope == NewsScope.WORLD -> stringResource(R.string.news_world_title)
    // The only state whose name needs an article in German
    state == GermanState.SAARLAND -> stringResource(R.string.news_saarland_title)
    else -> stringResource(R.string.news_region_title, scopeName(scope, state))
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.controls

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.ui.pages.ButtonLook
import de.schnebeck.photoframe.ui.pages.FrameActions
import de.schnebeck.photoframe.ui.pages.FramePage
import de.schnebeck.photoframe.ui.pages.StackButton

/** Shares of the width with all entries in one line: long words get more of it than short ones. */
private const val LONG_WORD = 1.25f
private const val SHORT_WORD = 0.85f

private class ShelfEntry(
    @param:StringRes val text: Int,
    @param:DrawableRes val icon: Int?,
    val share: Float = 1f,
    val look: ButtonLook = ButtonLook.PLAIN,
    val onClick: () -> Unit,
)

/**
 * The pages, one tap away from the photo. The shelf stands on a ground of its own, because its
 * buttons lead away from the photo while those above it act on the photo.
 */
@Composable
fun PageShelf(content: ControlsContent, plan: ControlsPlan, actions: FrameActions) {
    val style = plan.shelfStyle
    val entries = entriesOf(content, actions)
    Column(
        Modifier
            .fillMaxWidth()
            .background(style.colors.ground)
            .padding(horizontal = style.padding, vertical = style.gap),
        verticalArrangement = Arrangement.spacedBy(style.gap),
    ) {
        entries.chunked(plan.shelfColumns).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
                line.forEach { entry ->
                    val share = if (style.isWide) entry.share else 1f
                    val modifier = Modifier.weight(share)
                    StackButton(stringResource(entry.text), entry.icon, style, entry.onClick, modifier, entry.look)
                }
            }
        }
    }
}

/** What has nothing to show has no button. The way back is always the last one. */
private fun entriesOf(content: ControlsContent, actions: FrameActions): List<ShelfEntry> = listOfNotNull(
    ShelfEntry(CoreR.string.overlay_weather, CoreR.drawable.ic_weather_partly_cloudy) {
        actions.open(FramePage.Weather)
    },
    ShelfEntry(R.string.controls_dates, CoreR.drawable.ic_calendar) { actions.open(FramePage.Agenda) },
    ShelfEntry(CoreR.string.news_title, CoreR.drawable.ic_news, LONG_WORD) { actions.open(FramePage.News()) }
        .takeIf { content.hasNews },
    ShelfEntry(CoreR.string.quotes_title, CoreR.drawable.ic_quote) { actions.open(FramePage.Quote) }
        .takeIf { content.hasQuote },
    ShelfEntry(R.string.menu_more, icon = null, SHORT_WORD) { actions.open(FramePage.More) },
    ShelfEntry(R.string.page_back, CoreR.drawable.ic_photo, LONG_WORD, ButtonLook.BACK, actions::close),
)

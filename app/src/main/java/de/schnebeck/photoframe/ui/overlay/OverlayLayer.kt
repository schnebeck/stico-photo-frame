// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.data.info.FrameInfo
import de.schnebeck.photoframe.domain.info.SpecialDay
import de.schnebeck.photoframe.domain.info.SpecialDays
import de.schnebeck.photoframe.domain.info.WeatherReport
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.model.OverlayPosition
import de.schnebeck.photoframe.domain.model.OverlaySettings
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.domain.notes.FrameNote
import de.schnebeck.photoframe.domain.slideshow.RoundPlace
import de.schnebeck.photoframe.ui.common.LocalSampleInfo
import de.schnebeck.photoframe.ui.common.containerFactory
import de.schnebeck.photoframe.ui.common.rememberCurrentMinute
import de.schnebeck.photoframe.ui.common.rememberSpecialDays
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/** Weight of an unused side next to an overlay in the middle. */
private const val EMPTY_SIDE_WEIGHT = 0.15f

private val overlayRows = listOf(
    Alignment.TopCenter to listOf(OverlayPosition.TOP_START, OverlayPosition.TOP_CENTER, OverlayPosition.TOP_END),
    Alignment.Center to listOf(OverlayPosition.CENTER_START, OverlayPosition.CENTER, OverlayPosition.CENTER_END),
    Alignment.BottomCenter to
        listOf(OverlayPosition.BOTTOM_START, OverlayPosition.BOTTOM_CENTER, OverlayPosition.BOTTOM_END),
)

/** Current weather, special days and other information. */
@Composable
fun rememberFrameInfo(): FrameInfo {
    LocalSampleInfo.current?.let { return it.info }
    val info by overlayViewModel().info.collectAsStateWithLifecycle()
    return info
}

/** Place the weather is shown for, or null if none is chosen. */
@Composable
fun rememberWeatherPlace(): WeatherPlace? {
    LocalSampleInfo.current?.let { return it.place }
    val place by overlayViewModel().place.collectAsStateWithLifecycle()
    return place
}

/** Notes that somebody has read; the calendar marks their days. */
@Composable
fun rememberReadNotes(): List<FrameNote> {
    LocalSampleInfo.current?.let { return it.notes }
    val notes by overlayViewModel().notes.collectAsStateWithLifecycle()
    return notes
}

@Composable
private fun overlayViewModel(): OverlayViewModel =
    viewModel(factory = containerFactory { OverlayViewModel(it.info, it.settings, it.notes) })

/** All switched-on overlays at their places on a grid of three by three fields. */
@Composable
fun OverlayLayer(
    settings: OverlaySettings,
    photos: List<Photo>,
    place: RoundPlace?,
    modifier: Modifier = Modifier,
) {
    val info = rememberFrameInfo()
    val now = rememberCurrentMinute()
    val days = rememberSpecialDays(info, rememberReadNotes(), now.toLocalDate())
    BoxWithConstraints(modifier.fillMaxSize()) {
        val style = OverlayStyle.of(maxWidth, maxHeight)
        val isPortrait = maxHeight > maxWidth
        Box(Modifier.fillMaxSize().padding(style.padding)) {
            val content = OverlayContent(settings, info, days, photos, place, now, style, isPortrait)
            overlayRows.forEach { (alignment, positions) -> OverlayRow(alignment, positions, content) }
        }
    }
}

private class OverlayContent(
    val settings: OverlaySettings,
    info: FrameInfo,
    days: SpecialDays,
    val photos: List<Photo>,
    val place: RoundPlace?,
    val now: LocalDateTime,
    val style: OverlayStyle,
    val isPortrait: Boolean,
) {
    val today: LocalDate = now.toLocalDate()
    val weather: WeatherReport? = info.weather?.takeIf { it.isCurrent(Instant.now()) }
    val event: SpecialDay? = days.upcoming.firstOrNull()
    val marks = CalendarMarks.of(days, YearMonth.from(today), settings.placement(OverlayKind.BIRTHDAYS).enabled)

    fun kindsAt(position: OverlayPosition): List<OverlayKind> = OverlayKind.entries.filter { kind ->
        settings.placement(kind).let { it.enabled && it.position == position }
    }
}

/**
 * The fields share the width, so that long texts wrap instead of covering their neighbour. On a
 * display in portrait format, the middle field has a line of its own towards the photo.
 */
@Composable
private fun BoxScope.OverlayRow(
    alignment: Alignment,
    positions: List<OverlayPosition>,
    content: OverlayContent,
) {
    val (start, center, end) = positions.map(content::kindsAt)
    if (start.isEmpty() && center.isEmpty() && end.isEmpty()) {
        return
    }
    val isSideUsed = start.isNotEmpty() || end.isNotEmpty()
    if (!content.isPortrait || center.isEmpty() || !isSideUsed) {
        FieldRow(start, center, end, content, rowAlignment(alignment), Modifier.align(alignment))
        return
    }
    Column(Modifier.align(alignment), verticalArrangement = Arrangement.spacedBy(content.style.spacing)) {
        val middle = @Composable {
            OverlayField(center, Alignment.CenterHorizontally, content, Modifier.fillMaxWidth())
        }
        if (alignment == Alignment.BottomCenter) {
            middle()
        }
        FieldRow(start, emptyList(), end, content, rowAlignment(alignment), Modifier)
        if (alignment != Alignment.BottomCenter) {
            middle()
        }
    }
}

@Composable
private fun FieldRow(
    start: List<OverlayKind>,
    center: List<OverlayKind>,
    end: List<OverlayKind>,
    content: OverlayContent,
    verticalAlignment: Alignment.Vertical,
    modifier: Modifier,
) {
    val isSideUsed = start.isNotEmpty() || end.isNotEmpty()
    val sideWeight = if (center.isEmpty() || isSideUsed) 1f else EMPTY_SIDE_WEIGHT
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(content.style.spacing),
        verticalAlignment = verticalAlignment,
    ) {
        OverlayField(start, Alignment.Start, content, Modifier.weight(sideWeight))
        if (center.isNotEmpty()) {
            OverlayField(center, Alignment.CenterHorizontally, content, Modifier.weight(1f))
        }
        OverlayField(end, Alignment.End, content, Modifier.weight(sideWeight))
    }
}

private fun rowAlignment(alignment: Alignment): Alignment.Vertical = when (alignment) {
    Alignment.TopCenter -> Alignment.Top
    Alignment.BottomCenter -> Alignment.Bottom
    else -> Alignment.CenterVertically
}

@Composable
private fun OverlayField(
    kinds: List<OverlayKind>,
    alignment: Alignment.Horizontal,
    content: OverlayContent,
    modifier: Modifier,
) {
    Column(
        modifier,
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(content.style.spacing),
    ) {
        kinds.forEach { kind ->
            when (kind) {
                OverlayKind.CLOCK -> ClockOverlay(content.now, content.style)
                OverlayKind.CALENDAR -> CalendarOverlay(content.today, content.marks, content.style)
                OverlayKind.WEATHER -> content.weather?.let { WeatherOverlay(it, content.style) }
                OverlayKind.BIRTHDAYS -> content.event?.let { EventOverlay(it, content.today, content.style) }
                OverlayKind.COUNTER -> content.place?.let { CounterOverlay(it, content.style) }
                OverlayKind.CAPTION -> CaptionOverlay(content.photos, content.settings.photoDate, content.style)
            }
        }
    }
}

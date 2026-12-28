// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.calendar

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.domain.model.CalendarForm
import de.schnebeck.photoframe.domain.model.CalendarPaper
import de.schnebeck.photoframe.domain.model.FrameLayout
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.slideshow.PageArea
import de.schnebeck.photoframe.domain.slideshow.PageLayout
import de.schnebeck.photoframe.domain.slideshow.PagePlanner
import de.schnebeck.photoframe.ui.overlay.Ink
import de.schnebeck.photoframe.ui.overlay.OverlayStyle
import de.schnebeck.photoframe.ui.slideshow.LoadedSlide
import de.schnebeck.photoframe.ui.theme.FrameColors

/** Information that is worth a panel. The caption stays on the photo, and the counter only joins the others. */
private val panelKinds = OverlayKind.entries - setOf(OverlayKind.CAPTION, OverlayKind.COUNTER)

/** The strip with the day line leaves weather and events to the page with the overview. */
private val stripKinds = listOf(OverlayKind.CLOCK, OverlayKind.CALENDAR)

/** Look and division of the calendar pages on a display of the given size. */
@Immutable
class CalendarPages(
    private val width: Dp,
    private val height: Dp,
    val form: CalendarForm,
    isLight: Boolean,
    hasCounter: Boolean,
) {
    val paper: Color = if (isLight) FrameColors.CalendarPaper else FrameColors.Panel
    val style = OverlayStyle.of(width, height, if (isLight) Ink.OnLightPaper else Ink.OnDarkPaper)
    val dayLine = DayLineGrid(width - style.panelPadding * 2, style)

    /** Line at the top of the month sheet; the day line has a free place beside the month. */
    val counterHeight: Dp = if (hasCounter) style.counterHeight else 0.dp
    private val planner = PagePlanner(
        minPanelWidth = style.minPanelWidth.value,
        minPanelHeight = minPanelHeight().value,
        margin = style.photoMargin.value,
        isStrip = form == CalendarForm.DAY_LINE,
    )

    /** Without a slide, the page is divided as for a usual photo in landscape format. */
    fun layoutFor(slide: LoadedSlide?): PageLayout =
        planner.plan(width.value, height.value, slide?.ratio ?: USUAL_RATIO)

    private fun minPanelHeight(): Dp = when (form) {
        CalendarForm.MONTH_SHEET ->
            counterHeight + if (height > width) style.stackPanelHeight else style.minPanelHeight
        CalendarForm.DAY_LINE -> dayLine.panelHeight
    }

    companion object {
        private const val USUAL_RATIO = 1.5f

        /** Null if the photo takes the whole display. */
        fun of(width: Dp, height: Dp, settings: FrameSettings): CalendarPages? {
            val appearance = settings.appearance
            val kinds = if (appearance.calendarForm == CalendarForm.DAY_LINE) stripKinds else panelKinds
            val hasContent = kinds.any { settings.overlays.placement(it).enabled }
            if (appearance.layout == FrameLayout.PHOTO || !hasContent) {
                return null
            }
            val isLight = appearance.paper == CalendarPaper.LIGHT
            val hasCounter = settings.overlays.counter.enabled
            return CalendarPages(width, height, appearance.calendarForm, isLight, hasCounter)
        }
    }
}

/** Puts an element on its area of the page. */
fun Modifier.place(area: PageArea): Modifier =
    offset(area.left.dp, area.top.dp).size(area.width.dp, area.height.dp)

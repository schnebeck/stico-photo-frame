// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.model.AppearanceSettings
import de.schnebeck.photoframe.domain.model.BackgroundStyle
import de.schnebeck.photoframe.domain.model.CalendarForm
import de.schnebeck.photoframe.domain.model.CalendarPaper
import de.schnebeck.photoframe.domain.model.FrameLayout
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.model.OverlayPlacement
import de.schnebeck.photoframe.domain.model.OverlayPosition
import de.schnebeck.photoframe.domain.model.OverlaySettings
import de.schnebeck.photoframe.domain.model.PhotoDateMode
import de.schnebeck.photoframe.ui.settings.overlayTexts
import de.schnebeck.photoframe.ui.settings.rows.BorderColors
import de.schnebeck.photoframe.ui.settings.rows.formatHex

private const val PLACES_PER_LINE = 3

/** Steps for the settings of the pages "Appearance" and "Overlays". */
class DemoLook(settings: FrameSettings, isLandscape: Boolean) {
    /** Without the slow zoom, the photo keeps its place while only the look changes. */
    private val base = settings.copy(slideshow = settings.slideshow.copy(kenBurns = false))
    private val current = base.appearance
    private val fullScreen = base.look { copy(layout = FrameLayout.PHOTO) }

    /** Leaves a wide area of the display free, on which the background is visible. */
    private val narrowPicture = if (isLandscape) DemoPicture.BALLOON else DemoPicture.SEA

    fun steps(): List<DemoStep> = listOf(
        layouts(), papers(), backgrounds(), borderColors(), enhancement(),
        places(),
    ) + OverlayKind.entries.map(::overlay) + dates()

    private fun layouts(): DemoStep {
        val hint = DemoText(CoreR.string.calendar_form_hint)
        val isCalendar = current.layout == FrameLayout.CALENDAR
        val line = base.look { copy(layout = FrameLayout.CALENDAR, calendarForm = CalendarForm.DAY_LINE) }
        val sheet = base.look { copy(layout = FrameLayout.CALENDAR, calendarForm = CalendarForm.MONTH_SHEET) }
        val isLine = isCalendar && current.calendarForm == CalendarForm.DAY_LINE
        val isSheet = isCalendar && current.calendarForm == CalendarForm.MONTH_SHEET
        val sheetName = DemoText(CoreR.string.calendar_month_sheet)
        val sheetHint = DemoText(CoreR.string.overlay_calendar_hint)
        return DemoStep(
            CoreR.string.appearance_layout,
            DemoBeat(DemoText(CoreR.string.calendar_day_line), hint, line, listOf(DemoPicture.SEA), isChosen = isLine),
            DemoBeat(sheetName, sheetHint, sheet, listOf(DemoPicture.MOUNTAINS), isChosen = isSheet),
            DemoBeat(sheetName, sheetHint, sheet, listOf(DemoPicture.LIGHTHOUSE), isChosen = isSheet),
            DemoBeat(
                DemoText(CoreR.string.layout_photo), null, fullScreen, listOf(DemoPicture.MEADOW),
                isChosen = !isCalendar,
            ),
        )
    }

    private fun papers(): DemoStep {
        val names = mapOf(
            CalendarPaper.LIGHT to CoreR.string.paper_light,
            CalendarPaper.DARK to CoreR.string.paper_dark,
        )
        return DemoStep(
            CoreR.string.calendar_paper,
            names.map { (paper, name) ->
                val settings = base.look { copy(layout = FrameLayout.CALENDAR, paper = paper) }
                val isChosen = current.layout == FrameLayout.CALENDAR && current.paper == paper
                DemoBeat(DemoText(name), null, settings, listOf(DemoPicture.SEA), isChosen = isChosen)
            },
        )
    }

    private fun backgrounds(): DemoStep {
        val names = mapOf(
            BackgroundStyle.SOLID to CoreR.string.background_solid,
            BackgroundStyle.ADAPTIVE_BLUR to CoreR.string.background_blur,
        )
        val hint = DemoText(CoreR.string.appearance_background_hint)
        return DemoStep(
            CoreR.string.appearance_background,
            names.map { (style, name) ->
                val settings = fullScreen.look { copy(background = style) }
                val isChosen = current.background == style
                DemoBeat(DemoText(name), hint, settings, listOf(narrowPicture), isChosen = isChosen)
            },
        )
    }

    private fun borderColors() = DemoStep(
        CoreR.string.appearance_border,
        BorderColors.map { color ->
            DemoBeat(
                value = DemoText(R.string.demo_value, formatHex(color)),
                note = null,
                settings = fullScreen.look { copy(background = BackgroundStyle.SOLID, borderColor = color) },
                pictures = listOf(narrowPicture),
                isChosen = current.borderColor == color,
                seconds = DemoBeat.FLASH,
            )
        },
    )

    private fun enhancement() = DemoStep(
        CoreR.string.appearance_enhance,
        listOf(false, true).map { isOn ->
            DemoBeat(
                value = switchText(isOn),
                note = DemoText(CoreR.string.appearance_enhance_hint),
                settings = base.look { copy(autoEnhance = isOn) },
                pictures = listOf(DemoPicture.HAZE),
                isChosen = current.autoEnhance == isOn,
            )
        },
    )

    /** The clock visits all nine places. */
    private fun places() = DemoStep(
        R.string.demo_places,
        OverlayPosition.entries.mapIndexed { index, position ->
            val line = index / PLACES_PER_LINE + 1
            val column = index % PLACES_PER_LINE + 1
            DemoBeat(
                value = DemoText(CoreR.string.overlay_position, DemoText(CoreR.string.overlay_clock), line, column),
                note = DemoText(R.string.demo_places_hint),
                settings = fullScreen.copy(overlays = only(OverlayKind.CLOCK, position)),
                pictures = listOf(DemoPicture.MEADOW),
                seconds = DemoBeat.FLASH,
            )
        },
    )

    private fun overlay(kind: OverlayKind): DemoStep {
        val (title, hint) = overlayTexts(kind)
        val placement = base.overlays.placement(kind)
        val settings = fullScreen.copy(overlays = only(kind, placement.position))
        val picture = if (kind == OverlayKind.CAPTION) DemoPicture.SEA else DemoPicture.MOUNTAINS
        val beat = DemoBeat(
            switchText(isOn = true), DemoText(hint), settings, listOf(picture), isChosen = placement.enabled,
        )
        return DemoStep(title, beat)
    }

    private fun dates(): DemoStep {
        val names = mapOf(
            PhotoDateMode.OFF to CoreR.string.photo_date_off,
            PhotoDateMode.WITHOUT_CAPTION to CoreR.string.photo_date_without_caption,
            PhotoDateMode.ALWAYS to CoreR.string.photo_date_always,
        )
        return DemoStep(
            CoreR.string.overlay_photo_date,
            names.map { (mode, name) ->
                val caption = only(OverlayKind.CAPTION, base.overlays.caption.position).copy(photoDate = mode)
                val picture = if (mode == PhotoDateMode.WITHOUT_CAPTION) DemoPicture.VILLAGE else DemoPicture.SEA
                DemoBeat(
                    value = DemoText(name),
                    note = DemoText(CoreR.string.overlay_photo_date_hint),
                    settings = fullScreen.copy(overlays = caption),
                    pictures = listOf(picture),
                    isChosen = base.overlays.photoDate == mode,
                )
            },
        )
    }

    private fun only(kind: OverlayKind, position: OverlayPosition): OverlaySettings =
        OverlayKind.entries.fold(base.overlays.copy(photoDate = PhotoDateMode.OFF)) { settings, other ->
            settings.with(other, OverlayPlacement(other == kind, position))
        }
}

fun switchText(isOn: Boolean) = DemoText(if (isOn) R.string.demo_on else R.string.demo_off)

private fun FrameSettings.look(change: AppearanceSettings.() -> AppearanceSettings) =
    copy(appearance = appearance.change())

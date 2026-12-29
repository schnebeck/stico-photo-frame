// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import de.schnebeck.photoframe.domain.model.BackgroundStyle
import de.schnebeck.photoframe.domain.model.CalendarForm
import de.schnebeck.photoframe.domain.model.CalendarPaper
import de.schnebeck.photoframe.domain.model.FrameLayout
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.OverlayKind
import de.schnebeck.photoframe.domain.model.OverlayPosition
import de.schnebeck.photoframe.domain.model.PhotoDateMode
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.TransitionStyle
import de.schnebeck.photoframe.domain.model.VideoMode
import de.schnebeck.photoframe.ui.pages.AgendaTab
import de.schnebeck.photoframe.ui.pages.WeatherTab
import de.schnebeck.photoframe.ui.settings.rows.BorderColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DemoTourTest {
    private val base = FrameSettings(slideshow = SlideshowSettings(transition = TransitionStyle.SUBTLE_SLIDE))
    private val tour = demoTour(DemoOccasion.SETTINGS, base, isLandscape = true)
    private val beats = List(tour.size, tour::beat)

    @Test
    fun `every value of the settings that change the look appears`() {
        val looks = beats.map { it.settings.appearance }
        assertEquals(FrameLayout.entries.toSet(), looks.map { it.layout }.toSet())
        assertEquals(CalendarForm.entries.toSet(), looks.map { it.calendarForm }.toSet())
        assertEquals(CalendarPaper.entries.toSet(), looks.map { it.paper }.toSet())
        assertEquals(BackgroundStyle.entries.toSet(), looks.map { it.background }.toSet())
        assertEquals(setOf(true, false), looks.map { it.autoEnhance }.toSet())
        assertTrue(looks.map { it.borderColor }.containsAll(BorderColors))
        val slideshows = beats.map { it.settings.slideshow }
        assertEquals(TransitionStyle.entries.toSet(), slideshows.map { it.transition }.toSet())
        assertEquals(setOf(true, false), slideshows.map { it.kenBurns }.toSet())
        val overlays = beats.map { it.settings.overlays }
        assertEquals(PhotoDateMode.entries.toSet(), overlays.map { it.photoDate }.toSet())
        assertEquals(OverlayPosition.entries.toSet(), overlays.map { it.clock.position }.toSet())
        for (kind in OverlayKind.entries) {
            assertTrue(overlays.any { all -> OverlayKind.entries.filter { all.placement(it).enabled } == listOf(kind) })
        }
    }

    @Test
    fun `every page appears`() {
        val covers = beats.mapNotNull { it.cover }
        assertEquals(WeatherTab.entries, covers.filterIsInstance<DemoCover.Weather>().map { it.tab })
        assertEquals(AgendaTab.entries, covers.filterIsInstance<DemoCover.Agenda>().map { it.tab })
        assertTrue(covers.containsAll(listOf(DemoCover.Quote, DemoCover.Folders, DemoCover.Notes, DemoCover.NoteDay)))
        assertTrue(covers.any { it is DemoCover.News })
        assertEquals(listOf(false, true), covers.filterIsInstance<DemoCover.Overview>().map { it.hasControls })
        assertEquals(setOf(true, false), covers.filterIsInstance<DemoCover.Day>().map { it.isHoliday }.toSet())
        assertEquals(setOf(true, false), covers.filterIsInstance<DemoCover.Night>().map { it.hasClock }.toSet())
        assertTrue(covers.any { it is DemoCover.Photos && it.isFavorite })
        assertTrue(covers.any { it is DemoCover.Photos && it.isAsking })
    }

    @Test
    fun `the demo is short and starts with the frame as it is set up`() {
        assertEquals(base, beats.first().settings)
        assertTrue(beats.sumOf { it.seconds } < 270, "${beats.sumOf { it.seconds }} s")
        assertTrue(beats.all { it.seconds in DemoBeat.FLASH..DemoBeat.LONG })
    }

    @Test
    fun `a frame without an account shows the same steps with the default settings`() {
        val showcase = demoTour(DemoOccasion.SHOWCASE, FrameSettings(), isLandscape = true)
        assertEquals(tour.steps.map { it.title }, showcase.steps.map { it.title })
        val start = showcase.beat(0)
        assertEquals(DemoOccasion.SHOWCASE.startValue, start.value.id)
        assertFalse(start.isChosen)
        val chosen = showcase.steps[1].beats.filter { it.isChosen }.map { it.settings.slideshow.transition }
        assertEquals(listOf(SlideshowSettings().transition), chosen)
    }

    @Test
    fun `the current value of a setting is marked`() {
        val marked = beats.filter { it.isChosen && it.settings.slideshow.transition != base.slideshow.transition }
        assertTrue(marked.isEmpty())
        val chosen = tour.steps[1].beats.filter { it.isChosen }.map { it.settings.slideshow.transition }
        assertEquals(listOf(TransitionStyle.SUBTLE_SLIDE), chosen)
    }

    @Test
    fun `pairs of portraits only appear on a wide display`() {
        assertTrue(beats.any { it.pictures.size == 2 })
        val portrait = demoTour(DemoOccasion.SETTINGS, base, isLandscape = false)
        assertTrue(List(portrait.size, portrait::beat).all { it.pictures.size == 1 })
    }

    @Test
    fun `a video runs long enough to be noticed`() {
        assertEquals(listOf(DemoBeat.LONG), beats.filter { it.isVideo }.map { it.seconds })
        assertTrue(beats.filter { it.isVideo }.all { it.isRunning && it.isChosen })
        val without = FrameSettings(slideshow = SlideshowSettings(videos = VideoMode.OFF))
        val tour = demoTour(DemoOccasion.SETTINGS, without, isLandscape = true)
        assertTrue(List(tour.size, tour::beat).none { it.isVideo && it.isChosen })
    }

    @Test
    fun `the buttons go from step to step and around the end`() {
        val second = tour.nextStep(0)
        assertEquals(1, tour.stepOf(second))
        assertEquals(0, tour.previousStep(second))
        assertEquals(second, tour.previousStep(second + 1))
        assertEquals(0, tour.next(tour.size - 1))
        assertEquals(0, tour.nextStep(tour.size - 1))
        assertEquals(tour.steps.size - 1, tour.stepOf(tour.previousStep(0)))
    }
}

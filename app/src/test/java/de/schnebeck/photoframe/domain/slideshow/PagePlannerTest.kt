// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class PagePlannerTest {
    private val planner = PagePlanner(minPanelWidth = 310f, minPanelHeight = 280f, margin = 16f)

    @ParameterizedTest
    @CsvSource(
        "1280, 800, 1.5, false",
        "1280, 800, 1.33, false",
        "1280, 800, 0.67, false",
        "1280, 800, 1.0, false",
        "1280, 800, 3.0, true",
        "800, 1280, 1.5, true",
        "800, 1280, 0.67, true",
        "800, 1280, 3.0, true",
        "1024, 768, 1.33, false",
        "1920, 1080, 1.78, false",
    )
    fun `the panel is where the photo gets larger`(width: Float, height: Float, ratio: Float, isBelow: Boolean) {
        assertEquals(isBelow, planner.plan(width, height, ratio).isPanelBelow)
    }

    @Test
    fun `photo and panel share the display without overlapping`() {
        for (width in 320..2000 step 240) {
            for (height in 320..2000 step 240) {
                for (ratio in listOf(0.3f, 0.67f, 1f, 1.5f, 1.78f, 4f)) {
                    val page = planner.plan(width.toFloat(), height.toFloat(), ratio)
                    val case = "$width x $height, $ratio: $page"
                    assertEquals(ratio, page.photo.width / page.photo.height, 0.01f, case)
                    assertTrue(page.photo.width > 0 && page.photo.left >= 0 && page.photo.top >= 0, case)
                    assertTrue(page.photo.left + page.photo.width <= width + 0.5f, case)
                    assertTrue(page.photo.top + page.photo.height <= height + 0.5f, case)
                    if (page.isPanelBelow) {
                        assertTrue(page.photo.top + page.photo.height <= page.panel.top + 0.5f, case)
                    } else {
                        assertTrue(page.photo.left >= page.panel.width - 0.5f, case)
                    }
                }
            }
        }
    }

    @Test
    fun `the panel takes the space the photo leaves free`() {
        val portrait = planner.plan(1280f, 800f, 0.8f)
        assertTrue(portrait.panel.width > 310f)
        assertTrue(portrait.panel.width <= 640f)
        assertEquals(768f, portrait.photo.height, 0.5f)
    }

    @Test
    fun `a line of days always has its place below the photo`() {
        val lines = PagePlanner(minPanelWidth = 310f, minPanelHeight = 230f, margin = 16f, isStrip = true)
        val page = lines.plan(1280f, 800f, 0.67f)
        assertTrue(page.isPanelBelow)
        assertEquals(230f, page.panel.height, 0.5f)
        assertEquals(1280f, page.panel.width, 0.5f)
        val portrait = lines.plan(800f, 1280f, 1.5f)
        assertEquals(230f, portrait.panel.height, 0.5f)
        assertEquals(800f - 32f, portrait.photo.width, 0.5f)
    }
}

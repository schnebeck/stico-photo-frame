// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val Ratios = listOf(0.3f, 0.67f, 1f, 1.33f, 1.5f, 1.78f, 4f)

class PagePlannerTest {
    private val sheet = PagePlanner()

    @Test
    fun `the information keeps its place and size whatever the format of the photo`() {
        for (planner in listOf(sheet, PagePlanner(stripHeight = 140f))) {
            for ((width, height) in listOf(1280f to 800f, 1024f to 768f, 800f to 1280f, 800f to 800f)) {
                val pages = Ratios.map { planner.plan(width, height, it) }
                assertEquals(1, pages.map { it.panel }.distinct().size, "$width x $height")
                assertEquals(1, pages.map { it.window }.distinct().size, "$width x $height")
            }
        }
    }

    @Test
    fun `a wide display gives a quarter to the information and the rest to the photo`() {
        val page = sheet.plan(1280f, 800f, 1.5f)
        assertFalse(page.isPanelBelow)
        assertEquals(PageArea(0f, 0f, 320f, 800f), page.panel)
        assertEquals(PageArea(320f, 0f, 960f, 800f), page.window)
        assertEquals(PageArea(320f, 80f, 960f, 640f), page.photo)
    }

    @Test
    fun `a tall display has the information in the lower third`() {
        val page = sheet.plan(800f, 1200f, 1f)
        assertTrue(page.isPanelBelow)
        assertEquals(PageArea(0f, 800f, 800f, 400f), page.panel)
        assertEquals(PageArea(0f, 0f, 800f, 800f), page.photo)
    }

    @Test
    fun `the photo lies in the middle of its window and is as large as it allows`() {
        for (width in 320..2000 step 240) {
            for (height in 320..2000 step 240) {
                for (ratio in Ratios) {
                    val page = sheet.plan(width.toFloat(), height.toFloat(), ratio)
                    val case = "$width x $height, $ratio: $page"
                    val (photo, window) = page.photo to page.window
                    assertEquals(ratio, photo.width / photo.height, 0.01f, case)
                    assertEquals(window.left + window.width / 2, photo.left + photo.width / 2, 0.5f, case)
                    assertEquals(window.top + window.height / 2, photo.top + photo.height / 2, 0.5f, case)
                    val free = minOf(window.width - photo.width, window.height - photo.height)
                    assertEquals(0f, free, 0.5f, case)
                }
            }
        }
    }

    @Test
    fun `window and panel cover the display without overlapping`() {
        for (planner in listOf(sheet, PagePlanner(stripHeight = 140f))) {
            for ((width, height) in listOf(1280f to 800f, 800f to 1280f)) {
                val page = planner.plan(width, height, 1.5f)
                val covered = page.window.width * page.window.height + page.panel.width * page.panel.height
                assertEquals(width * height, covered, 1f)
                assertEquals(PageArea(0f, 0f, width, height), listOf(page.window, page.panel).bounds())
            }
        }
    }

    @Test
    fun `a line of days always has its place below the photo`() {
        val lines = PagePlanner(stripHeight = 140f)
        val wide = lines.plan(1280f, 800f, 0.67f)
        assertTrue(wide.isPanelBelow)
        assertEquals(PageArea(0f, 660f, 1280f, 140f), wide.panel)
        val tall = lines.plan(800f, 1280f, 1.5f)
        assertEquals(PageArea(0f, 1140f, 800f, 140f), tall.panel)
        assertEquals(800f, tall.photo.width, 0.5f)
    }
}

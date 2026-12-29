// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6
package de.schnebeck.photoframe.ui.onboarding

import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.model.FrameConfig
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.FrameSources
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SetupFormTest {
    private val credentials = FrameCredentials("https://a.example", "frame", "secret")
    private val empty = SetupForm.from(FrameConfig(credentials, FrameSources()))

    private fun folders(form: SetupForm) = (form.toConfig() as ConfigResult.Valid).config.sources.folders

    @Test
    fun `chosen and typed folders add up`() {
        val form = empty.toggled("/Family").toggled("/Sea, sun").copy(folders = "Photos/Garden, /Family")
        assertEquals(listOf("/Family", "/Sea, sun", "/Photos/Garden"), folders(form))
    }

    @Test
    fun `a second tap takes a folder back`() {
        val form = empty.toggled("/Family")
        assertTrue(form.hasFolders)
        assertFalse(form.toggled("/Family").hasFolders)
    }

    @Test
    fun `known folders are chosen if the account offers them`() {
        val sources = FrameSources(folders = listOf("/Family", "/Photos/Garden"))
        val form = SetupForm.from(FrameConfig(credentials, sources), offered = listOf("/Family", "/Sea"))
        assertEquals(listOf("/Family"), form.chosenFolders)
        assertEquals("/Photos/Garden", form.folders)
    }

    @Test
    fun `subfolders count for chosen folders only`() {
        val form = empty.toggled("/Family").reaching("/Family", true).toggled("/Sea").reaching("/Sea", true)
        val sources = (form.toggled("/Sea").toConfig() as ConfigResult.Valid).config.sources
        assertEquals(FrameSources(folders = listOf("/Family"), deepFolders = setOf("/Family")), sources)
        assertEquals(setOf("/Family"), SetupForm.from(FrameConfig(credentials, sources)).deepFolders)
    }
}

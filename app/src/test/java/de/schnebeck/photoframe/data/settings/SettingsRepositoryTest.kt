// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.schnebeck.photoframe.domain.model.FrameSettings
import java.nio.file.Path
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class SettingsRepositoryTest {
    @TempDir
    lateinit var folder: Path

    private fun TestScope.repository() = SettingsRepository(
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.resolve("settings.preferences_pb").toFile()
        },
    )

    private fun withoutNews(settings: FrameSettings) =
        settings.copy(interludes = settings.interludes.copy(hasNews = false))

    @Test
    fun `the defaults can be adapted to the device`() = runTest {
        val repository = repository()
        assertTrue(repository.currentSettings().interludes.hasNews)
        repository.initialize(::withoutNews)
        assertFalse(repository.currentSettings().interludes.hasNews)
    }

    @Test
    fun `stored settings are not adapted`() = runTest {
        val repository = repository()
        repository.update { it.copy(syncIntervalMinutes = 60) }
        val stored = repository.currentSettings()
        repository.initialize(::withoutNews)
        assertEquals(stored, repository.currentSettings())
    }
}

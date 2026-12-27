// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.nio.file.Path
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class PhotoMarkStoreTest {
    @TempDir
    lateinit var folder: Path

    private fun TestScope.store(): PhotoMarkStore {
        val scope: CoroutineScope = backgroundScope
        return PhotoMarkStore(
            PreferenceDataStoreFactory.create(scope = scope) { folder.resolve("marks.preferences_pb").toFile() },
        )
    }

    @Test
    fun `hearts and hidden photos can be set and taken back`() = runTest {
        val store = store()
        store.setFavorites(setOf("/A/1.jpg"), isFavorite = true)
        store.setFavorites(setOf("/A/2.jpg"), isFavorite = true)
        store.setHidden(setOf("/A/3.jpg"), isHidden = true)
        assertEquals(PhotoMarks(setOf("/A/1.jpg", "/A/2.jpg"), setOf("/A/3.jpg")), store.marks.first())
        store.setFavorites(setOf("/A/1.jpg"), isFavorite = false)
        store.setHidden(setOf("/A/3.jpg"), isHidden = false)
        assertEquals(PhotoMarks(setOf("/A/2.jpg"), emptySet()), store.marks.first())
    }

    @Test
    fun `another account starts without marks`() = runTest {
        val store = store()
        store.setFavorites(setOf("/A/1.jpg"), isFavorite = true)
        store.setHidden(setOf("/A/3.jpg"), isHidden = true)
        store.clear()
        assertEquals(PhotoMarks(), store.marks.first())
    }
}

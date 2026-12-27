// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Ids of the photos somebody has marked on this device. */
data class PhotoMarks(
    val favorites: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(),
)

/**
 * Hearts and hidden photos as lists of the places where the photos are. The files themselves are
 * neither copied nor changed. A mark outlives a photo that is missing for a while.
 */
class PhotoMarkStore(private val store: DataStore<Preferences>) {
    val marks: Flow<PhotoMarks> = store.data
        .map { PhotoMarks(it[KEY_FAVORITES].orEmpty(), it[KEY_HIDDEN].orEmpty()) }
        .distinctUntilChanged()

    suspend fun setFavorites(ids: Set<String>, isFavorite: Boolean) = change(KEY_FAVORITES, ids, isFavorite)

    suspend fun setHidden(ids: Set<String>, isHidden: Boolean) = change(KEY_HIDDEN, ids, isHidden)

    /** Forgets all marks, because the photos of another account have other paths. */
    suspend fun clear() {
        store.edit {
            it.remove(KEY_FAVORITES)
            it.remove(KEY_HIDDEN)
        }
    }

    private suspend fun change(key: Preferences.Key<Set<String>>, ids: Set<String>, isMarked: Boolean) {
        store.edit { preferences ->
            val marked = preferences[key].orEmpty()
            preferences[key] = if (isMarked) marked + ids else marked - ids
        }
    }

    private companion object {
        val KEY_FAVORITES = stringSetPreferencesKey("favoritePhotos")
        val KEY_HIDDEN = stringSetPreferencesKey("hiddenPhotos")
    }
}

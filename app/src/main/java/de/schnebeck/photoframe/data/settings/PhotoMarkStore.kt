// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Ids of the photos somebody has marked on this device. */
data class PhotoMarks(
    val favorites: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(),
) {
    val isEmpty: Boolean
        get() = favorites.isEmpty() && hidden.isEmpty()
}

/** The marks together with what the copy of them in the cloud still lacks. */
data class MarkState(
    val marks: PhotoMarks,
    /** Whether the cloud does not have these marks yet. */
    val isUnsaved: Boolean,
    /** Whether the cloud has not been asked yet for the marks of an earlier device. */
    val isAwaited: Boolean,
)

/**
 * Hearts and hidden photos as lists of the places where the photos are. The files themselves are
 * neither copied nor changed. A mark outlives a photo that is missing for a while.
 */
class PhotoMarkStore(private val store: DataStore<Preferences>) {
    val state: Flow<MarkState> = store.data.map(::stateOf).distinctUntilChanged()
    val marks: Flow<PhotoMarks> = state.map { it.marks }.distinctUntilChanged()

    suspend fun setFavorites(ids: Set<String>, isFavorite: Boolean) = change(KEY_FAVORITES, ids, isFavorite)

    suspend fun setHidden(ids: Set<String>, isHidden: Boolean) = change(KEY_HIDDEN, ids, isHidden)

    /** Forgets all marks, because the photos of another account have other paths. */
    suspend fun clear() {
        store.edit {
            it.remove(KEY_FAVORITES)
            it.remove(KEY_HIDDEN)
            it.remove(KEY_SAVED)
            it.remove(KEY_AWAITED)
        }
    }

    /** To be called when the device begins with an account, which may have marks of an earlier device. */
    suspend fun await() {
        store.edit { it[KEY_AWAITED] = true }
    }

    /** Adds the marks of an earlier device to those somebody has made meanwhile. */
    suspend fun adopt(earlier: PhotoMarks) {
        store.edit {
            it.remove(KEY_AWAITED)
            if (!earlier.isEmpty) {
                it.mark(KEY_FAVORITES, earlier.favorites, isMarked = true)
                it.mark(KEY_HIDDEN, earlier.hidden, isMarked = true)
            }
        }
    }

    /** The cloud has got [saved]. Marks that have changed since then are still outstanding. */
    suspend fun onSaved(saved: PhotoMarks) {
        store.edit { if (stateOf(it).marks == saved) it[KEY_SAVED] = true }
    }

    private suspend fun change(key: Preferences.Key<Set<String>>, ids: Set<String>, isMarked: Boolean) {
        store.edit { it.mark(key, ids, isMarked) }
    }

    private fun MutablePreferences.mark(key: Preferences.Key<Set<String>>, ids: Set<String>, isMarked: Boolean) {
        val marked = this[key].orEmpty()
        this[key] = if (isMarked) marked + ids else marked - ids
        this[KEY_SAVED] = false
    }

    /** A device without any mark has nothing to save, unless somebody has taken back the last one. */
    private fun stateOf(preferences: Preferences): MarkState {
        val marks = PhotoMarks(preferences[KEY_FAVORITES].orEmpty(), preferences[KEY_HIDDEN].orEmpty())
        val isUnsaved = preferences[KEY_SAVED]?.not() ?: !marks.isEmpty
        return MarkState(marks, isUnsaved, preferences[KEY_AWAITED] == true)
    }

    private companion object {
        val KEY_FAVORITES = stringSetPreferencesKey("favoritePhotos")
        val KEY_HIDDEN = stringSetPreferencesKey("hiddenPhotos")
        val KEY_SAVED = booleanPreferencesKey("marksSaved")
        val KEY_AWAITED = booleanPreferencesKey("marksAwaited")
    }
}

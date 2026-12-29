// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.settings

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.FrameSources
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** App settings and photo sources in a Preferences DataStore, one JSON document each. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    val settings: Flow<FrameSettings> = store.data
        .map { decode(it[KEY_SETTINGS], FrameSettings.serializer(), FrameSettings()) }
        .distinctUntilChanged()

    val sources: Flow<FrameSources> = store.data
        .map { decode(it[KEY_SOURCES], FrameSources.serializer(), FrameSources()) }
        .distinctUntilChanged()

    val lastSync: Flow<Instant?> = store.data
        .map { preferences -> preferences[KEY_LAST_SYNC]?.let(Instant::ofEpochMilli) }
        .distinctUntilChanged()

    suspend fun currentSettings(): FrameSettings = settings.first()

    suspend fun currentSources(): FrameSources = sources.first()

    suspend fun update(change: (FrameSettings) -> FrameSettings) {
        store.edit { preferences ->
            val current = decode(preferences[KEY_SETTINGS], FrameSettings.serializer(), FrameSettings())
            preferences[KEY_SETTINGS] = json.encodeToString(FrameSettings.serializer(), change(current))
        }
    }

    /** Lets [change] adapt the defaults. Settings that somebody has stored stay as they are. */
    suspend fun initialize(change: (FrameSettings) -> FrameSettings) {
        store.edit { preferences ->
            if (KEY_SETTINGS !in preferences) {
                preferences[KEY_SETTINGS] = json.encodeToString(FrameSettings.serializer(), change(FrameSettings()))
            }
        }
    }

    suspend fun saveSources(sources: FrameSources) {
        store.edit { it[KEY_SOURCES] = json.encodeToString(FrameSources.serializer(), sources) }
    }

    suspend fun updateSources(change: (FrameSources) -> FrameSources) {
        store.edit { preferences ->
            val current = decode(preferences[KEY_SOURCES], FrameSources.serializer(), FrameSources())
            preferences[KEY_SOURCES] = json.encodeToString(FrameSources.serializer(), change(current))
        }
    }

    suspend fun saveLastSync(time: Instant) {
        store.edit { it[KEY_LAST_SYNC] = time.toEpochMilli() }
    }

    /** Forgets the sources of an account; the display settings stay. */
    suspend fun clearSources() {
        store.edit {
            it.remove(KEY_SOURCES)
            it.remove(KEY_LAST_SYNC)
        }
    }

    private fun <T> decode(text: String?, serializer: KSerializer<T>, fallback: T): T {
        if (text == null) {
            return fallback
        }
        return try {
            json.decodeFromString(serializer, text)
        } catch (e: SerializationException) {
            Log.w(TAG, "Stored settings are unreadable, using defaults", e)
            fallback
        }
    }

    private companion object {
        const val TAG = "SettingsRepository"
        val KEY_SETTINGS = stringPreferencesKey("settings")
        val KEY_SOURCES = stringPreferencesKey("sources")
        val KEY_LAST_SYNC = longPreferencesKey("lastSync")
    }
}

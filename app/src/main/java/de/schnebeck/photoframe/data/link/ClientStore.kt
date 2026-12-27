// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Keeps the clients of the frame on the device. The list on the device decides, not the cloud. */
class ClientStore(private val store: DataStore<Preferences>) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    val config: Flow<LinkConfig> = store.data.map { decode(it[KEY]) }.distinctUntilChanged()

    suspend fun current(): LinkConfig = config.first()

    suspend fun update(change: (LinkConfig) -> LinkConfig): LinkConfig {
        val changed = store.edit { it[KEY] = json.encodeToString(LinkConfig.serializer(), change(decode(it[KEY]))) }
        return decode(changed[KEY])
    }

    private fun decode(text: String?): LinkConfig = try {
        text?.let { json.decodeFromString(LinkConfig.serializer(), it) } ?: LinkConfig()
    } catch (_: SerializationException) {
        LinkConfig()
    }

    private companion object {
        val KEY = stringPreferencesKey("clients")
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.config

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import de.schnebeck.photoframe.data.secure.SecurePreferences
import de.schnebeck.photoframe.domain.model.FrameCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Whether an account is stored; [Loading] holds until the encrypted file has been read. */
sealed interface CredentialState {
    data object Loading : CredentialState

    data object Missing : CredentialState

    data class Present(val credentials: FrameCredentials) : CredentialState
}

/** Keeps the access data encrypted with a key of the Android Keystore. */
class CredentialStore(context: Context) {
    private val mutex = Mutex()
    private val file = SecurePreferences(context, FILE_NAME)
    private val mutableState = MutableStateFlow<CredentialState>(CredentialState.Loading)

    val state: StateFlow<CredentialState> = mutableState.asStateFlow()

    /** Current access data, read from the encrypted file on first use. */
    suspend fun current(): FrameCredentials? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (mutableState.value == CredentialState.Loading) {
                mutableState.value = read(file.open())
            }
            (mutableState.value as? CredentialState.Present)?.credentials
        }
    }

    suspend fun save(credentials: FrameCredentials) = withContext(Dispatchers.IO) {
        mutex.withLock {
            file.open().edit(commit = true) {
                putString(KEY_URL, credentials.serverUrl)
                putString(KEY_USER, credentials.user)
                putString(KEY_PASSWORD, credentials.appPassword)
            }
            mutableState.value = CredentialState.Present(credentials)
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        mutex.withLock {
            file.open().edit(commit = true) { clear() }
            mutableState.value = CredentialState.Missing
        }
    }

    private fun read(preferences: SharedPreferences): CredentialState {
        val url = preferences.getString(KEY_URL, null)
        val user = preferences.getString(KEY_USER, null)
        val password = preferences.getString(KEY_PASSWORD, null)
        if (url == null || user == null || password == null) {
            return CredentialState.Missing
        }
        return CredentialState.Present(FrameCredentials(url, user, password))
    }

    private companion object {
        const val FILE_NAME = "credentials"
        const val KEY_URL = "url"
        const val KEY_USER = "user"
        const val KEY_PASSWORD = "appPassword"
    }
}

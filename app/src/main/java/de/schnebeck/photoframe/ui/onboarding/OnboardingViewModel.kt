// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.data.config.AccountRepository
import de.schnebeck.photoframe.data.config.QrConfigParser
import de.schnebeck.photoframe.data.webdav.ConnectionTester
import de.schnebeck.photoframe.data.webdav.FolderFinder
import de.schnebeck.photoframe.data.webdav.FolderLookup
import de.schnebeck.photoframe.domain.config.ConfigError
import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.config.ConnectionError
import de.schnebeck.photoframe.domain.config.ConnectionResult
import de.schnebeck.photoframe.domain.model.FrameConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What keeps the setup from finishing. */
sealed interface SetupProblem {
    data class Config(val error: ConfigError) : SetupProblem

    data class Connection(val error: ConnectionError, val detail: String?) : SetupProblem

    data class AccountUnknown(val user: String) : SetupProblem

    data object CodeExpired : SetupProblem
}

data class OnboardingState(
    val form: SetupForm = SetupForm(),
    val isManual: Boolean = false,
    val isChecking: Boolean = false,
    val problem: SetupProblem? = null,
    /** Folders of the account to choose from; null while the access data are still missing. */
    val offeredFolders: List<String>? = null,
) {
    /** The scanner rests while a code is being tested or its problem is shown. */
    val isScanning: Boolean
        get() = !isManual && !isChecking && problem == null && offeredFolders == null
}

class OnboardingViewModel(
    private val account: AccountRepository,
    private val connectionTester: ConnectionTester,
    private val folderFinder: FolderFinder,
) : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = mutableState.asStateFlow()
    private val mutableFinished = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Reports each completed setup once to the screen that is open at that time. */
    val finished: SharedFlow<Unit> = mutableFinished.asSharedFlow()

    fun onCodeScanned(payload: String) {
        if (mutableState.value.isScanning) {
            handle(QrConfigParser.parse(payload)) { SetupForm.from(it) }
        }
    }

    fun onFormChanged(form: SetupForm) {
        mutableState.update { it.copy(form = form, problem = null) }
    }

    fun onSubmitForm() {
        if (!mutableState.value.isChecking) {
            val form = mutableState.value.form
            handle(form.toConfig()) { form }
        }
    }

    fun onManualChanged(isManual: Boolean) {
        mutableState.update { it.copy(isManual = isManual, problem = null) }
    }

    fun onProblemDismissed() {
        mutableState.update { it.copy(problem = null) }
    }

    fun onFoldersDismissed() {
        mutableState.update {
            it.copy(form = it.form.copy(chosenFolders = emptyList()), problem = null, offeredFolders = null)
        }
    }

    /** [formOf] tells what the form shows while a usable configuration is being tested. */
    private fun handle(result: ConfigResult, formOf: (FrameConfig) -> SetupForm) {
        when (result) {
            is ConfigResult.Invalid ->
                mutableState.update { it.copy(problem = SetupProblem.Config(result.error)) }
            is ConfigResult.WithoutFolders -> {
                startChecking(formOf(result.config))
                viewModelScope.launch { offerFolders(result) }
            }
            is ConfigResult.Valid -> {
                startChecking(formOf(result.config))
                viewModelScope.launch { connect(result.config) }
            }
        }
    }

    private fun startChecking(form: SetupForm) {
        mutableState.update { it.copy(form = form, isChecking = true, problem = null) }
    }

    private fun stopChecking(problem: SetupProblem) {
        mutableState.update { it.copy(isChecking = false, problem = problem) }
    }

    /** A new password for the account of this frame keeps the folders it shows. */
    private suspend fun offerFolders(login: ConfigResult.WithoutFolders) {
        when (val lookup = folderFinder.find(login)) {
            is FolderLookup.Failed ->
                stopChecking(SetupProblem.Connection(lookup.reason.error, lookup.reason.detail))
            is FolderLookup.AccountUnknown -> stopChecking(SetupProblem.AccountUnknown(lookup.user))
            FolderLookup.CodeExpired -> stopChecking(SetupProblem.CodeExpired)
            is FolderLookup.Found -> {
                val sources = account.knownSources(lookup.credentials) ?: login.config.sources
                val form = SetupForm.from(FrameConfig(lookup.credentials, sources), lookup.folders)
                mutableState.update {
                    it.copy(form = form, isChecking = false, offeredFolders = lookup.folders)
                }
            }
        }
    }

    private suspend fun connect(config: FrameConfig) {
        when (val result = connectionTester.test(config)) {
            is ConnectionResult.Failed -> stopChecking(SetupProblem.Connection(result.error, result.detail))
            ConnectionResult.Ok -> {
                account.activate(config)
                mutableState.value = OnboardingState()
                mutableFinished.emit(Unit)
            }
        }
    }
}

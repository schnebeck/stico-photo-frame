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
}

data class OnboardingState(
    val form: SetupForm = SetupForm(),
    val isManual: Boolean = false,
    val isChecking: Boolean = false,
    val problem: SetupProblem? = null,
) {
    /** The scanner rests while a code is being tested or its problem is shown. */
    val isScanning: Boolean
        get() = !isManual && !isChecking && problem == null
}

class OnboardingViewModel(
    private val account: AccountRepository,
    private val connectionTester: ConnectionTester,
) : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = mutableState.asStateFlow()
    private val mutableFinished = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Reports each completed setup once to the screen that is open at that time. */
    val finished: SharedFlow<Unit> = mutableFinished.asSharedFlow()

    fun onCodeScanned(payload: String) {
        if (mutableState.value.isScanning) {
            handle(QrConfigParser.parse(payload))
        }
    }

    fun onFormChanged(form: SetupForm) {
        mutableState.update { it.copy(form = form, problem = null) }
    }

    fun onSubmitForm() {
        if (!mutableState.value.isChecking) {
            handle(mutableState.value.form.toConfig())
        }
    }

    fun onManualChanged(isManual: Boolean) {
        mutableState.update { it.copy(isManual = isManual, problem = null) }
    }

    fun onProblemDismissed() {
        mutableState.update { it.copy(problem = null) }
    }

    private fun handle(result: ConfigResult) {
        when (result) {
            is ConfigResult.Invalid ->
                mutableState.update { it.copy(problem = SetupProblem.Config(result.error)) }
            is ConfigResult.Valid -> connect(result.config)
        }
    }

    private fun connect(config: FrameConfig) {
        mutableState.update {
            it.copy(form = SetupForm.from(config), isChecking = true, problem = null)
        }
        viewModelScope.launch {
            when (val result = connectionTester.test(config)) {
                is ConnectionResult.Failed -> mutableState.update {
                    it.copy(isChecking = false, problem = SetupProblem.Connection(result.error, result.detail))
                }
                ConnectionResult.Ok -> {
                    account.activate(config)
                    mutableState.value = OnboardingState()
                    mutableFinished.emit(Unit)
                }
            }
        }
    }
}

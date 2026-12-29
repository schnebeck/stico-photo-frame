// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6
package de.schnebeck.photoframe.ui.onboarding

import de.schnebeck.photoframe.data.config.AccountRepository
import de.schnebeck.photoframe.data.webdav.ConnectionTester
import de.schnebeck.photoframe.data.webdav.FolderFinder
import de.schnebeck.photoframe.data.webdav.FolderLookup
import de.schnebeck.photoframe.domain.config.ConnectionResult
import de.schnebeck.photoframe.domain.model.FrameConfig
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.FrameSources
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val credentials = FrameCredentials("https://a.example", "frame", "secret")
    private val code = "nc://login/user:frame&password:secret&server:https://a.example"
    private val account = mockk<AccountRepository>(relaxed = true)
    private val tester = mockk<ConnectionTester>()
    private val finder = mockk<FolderFinder>()
    private val viewModel by lazy { OnboardingViewModel(account, tester, finder) }

    @BeforeEach
    fun prepare() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { account.knownSources(any()) } returns null
        coEvery { finder.find(any()) } returns FolderLookup.Found(credentials, listOf("/Family", "/Sea"))
        coEvery { tester.test(any()) } returns ConnectionResult.Ok
    }

    @AfterEach
    fun reset() = Dispatchers.resetMain()

    @Test
    fun `a login code leads to the choice of folders and then to the frame`() {
        viewModel.onCodeScanned(code)
        val state = viewModel.state.value
        assertEquals(listOf("/Family", "/Sea"), state.offeredFolders)
        assertFalse(state.isScanning || state.isChecking || state.form.hasFolders)
        viewModel.onFormChanged(state.form.toggled("/Sea"))
        viewModel.onSubmitForm()
        coVerify(exactly = 1) { account.activate(FrameConfig(credentials, FrameSources(listOf("/Sea")))) }
        assertNull(viewModel.state.value.offeredFolders)
    }

    @Test
    fun `a new password for the same account keeps the folders`() {
        val known = FrameSources(listOf("/Family", "/Photos/Garden"), quotesSource = "/quotes.txt")
        coEvery { account.knownSources(credentials) } returns known
        viewModel.onCodeScanned(code)
        viewModel.onSubmitForm()
        coVerify(exactly = 1) { account.activate(FrameConfig(credentials, known)) }
    }

    @Test
    fun `problems with the code appear beside the camera`() {
        coEvery { finder.find(any()) } returns FolderLookup.CodeExpired
        viewModel.onCodeScanned(code)
        assertEquals(SetupProblem.CodeExpired, viewModel.state.value.problem)
        assertNull(viewModel.state.value.offeredFolders)
        viewModel.onProblemDismissed()
        assertTrue(viewModel.state.value.isScanning)
    }

    @Test
    fun `going back drops the chosen folders`() {
        viewModel.onCodeScanned(code)
        viewModel.onFormChanged(viewModel.state.value.form.toggled("/Sea"))
        viewModel.onFoldersDismissed()
        assertFalse(viewModel.state.value.form.hasFolders)
        assertTrue(viewModel.state.value.isScanning)
    }
}

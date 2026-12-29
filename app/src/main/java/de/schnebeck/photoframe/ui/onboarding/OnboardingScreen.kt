// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.onboarding

import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.ui.about.AboutButton
import de.schnebeck.photoframe.ui.common.containerFactory

private val ScreenPadding = 32.dp
private val SectionSpacing = 20.dp
private val FormMaxWidth = 560.dp
private const val SCANNER_WEIGHT = 1.1f

/**
 * Setup by QR code or by hand. A frame that is set up passes [onClose], which leads back to it;
 * one without an account passes [onDemo] and offers to show what it can do.
 */
@Composable
fun OnboardingScreen(onClose: (() -> Unit)? = null, onDemo: (() -> Unit)? = null) {
    val viewModel = viewModel<OnboardingViewModel>(
        factory = containerFactory { OnboardingViewModel(it.account, it.connectionTester, it.folderFinder) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val packageManager = LocalContext.current.packageManager
    val hasCamera = remember { packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val showsForm = state.isManual || !hasCamera

    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.finished.collect { currentOnClose?.invoke() }
    }
    val folders = state.offeredFolders
    BackHandler(enabled = onClose != null || folders != null || (state.isManual && hasCamera)) {
        when {
            folders != null -> viewModel.onFoldersDismissed()
            state.isManual && hasCamera -> viewModel.onManualChanged(false)
            else -> onClose?.invoke()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .padding(ScreenPadding),
    ) {
        if (folders != null) {
            FolderStep(
                state = state,
                folders = folders,
                onFormChanged = viewModel::onFormChanged,
                onSubmit = viewModel::onSubmitForm,
                onBack = viewModel::onFoldersDismissed,
            )
        } else if (showsForm) {
            ManualSetup(
                state = state,
                hasCamera = hasCamera,
                onFormChanged = viewModel::onFormChanged,
                onSubmit = viewModel::onSubmitForm,
                onScan = { viewModel.onManualChanged(false) },
                onClose = onClose,
                onDemo = onDemo,
            )
        } else {
            ScanSetup(
                state = state,
                onCode = viewModel::onCodeScanned,
                onRetry = viewModel::onProblemDismissed,
                onManual = { viewModel.onManualChanged(true) },
                onClose = onClose,
                onDemo = onDemo,
            )
        }
    }
}

@Composable
private fun ScanSetup(
    state: OnboardingState,
    onCode: (String) -> Unit,
    onRetry: () -> Unit,
    onManual: () -> Unit,
    onClose: (() -> Unit)?,
    onDemo: (() -> Unit)?,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val texts: @Composable (Modifier) -> Unit = { modifier ->
            ScanInstructions(state, onRetry, onManual, onClose, onDemo, modifier)
        }
        if (maxWidth > maxHeight) {
            Row(horizontalArrangement = Arrangement.spacedBy(ScreenPadding)) {
                CameraPane(state.isScanning, onCode, Modifier.weight(SCANNER_WEIGHT).fillMaxHeight())
                texts(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenPadding)) {
                CameraPane(state.isScanning, onCode, Modifier.weight(SCANNER_WEIGHT).fillMaxWidth())
                texts(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ScanInstructions(
    state: OnboardingState,
    onRetry: () -> Unit,
    onManual: () -> Unit,
    onClose: (() -> Unit)?,
    onDemo: (() -> Unit)?,
    modifier: Modifier,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing, Alignment.CenterVertically),
    ) {
        Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.setup_scan_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SetupStatus(state)
        if (state.problem != null) {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.setup_scan_again)) }
        }
        TextButton(onClick = onManual) { Text(stringResource(R.string.setup_enter_manually)) }
        onClose?.let { TextButton(onClick = it) { Text(stringResource(CoreR.string.action_cancel)) } }
        onDemo?.let {
            DemoOffer(it)
            AboutButton()
        }
    }
}

@Composable
private fun ManualSetup(
    state: OnboardingState,
    hasCamera: Boolean,
    onFormChanged: (SetupForm) -> Unit,
    onSubmit: () -> Unit,
    onScan: () -> Unit,
    onClose: (() -> Unit)?,
    onDemo: (() -> Unit)?,
) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = FormMaxWidth),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineMedium)
            SetupFormFields(state.form, enabled = !state.isChecking, onFormChanged, onSubmit)
            SetupStatus(state)
            SetupFormActions(state.isChecking, onSubmit, onScan.takeIf { hasCamera }, onClose)
            onDemo?.let {
                DemoOffer(it)
                AboutButton()
            }
        }
    }
}

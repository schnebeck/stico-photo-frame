// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.domain.config.ConfigError
import de.schnebeck.photoframe.domain.config.ConnectionError

private val StatusSpacing = 12.dp
private val StatusPadding = 16.dp
private val ProgressSize = 24.dp
private val StatusShape = RoundedCornerShape(12.dp)

/** Progress of the connection test or the reason why the setup cannot go on. */
@Composable
fun SetupStatus(state: OnboardingState) {
    if (state.isChecking) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(StatusSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(ProgressSize))
            Text(stringResource(R.string.setup_checking))
        }
    }
    state.problem?.let { problem ->
        Text(
            text = problemText(problem),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.errorContainer, StatusShape)
                .padding(StatusPadding),
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun problemText(problem: SetupProblem): String = when (problem) {
    is SetupProblem.Config -> stringResource(problem.error.textId())
    is SetupProblem.AccountUnknown -> stringResource(R.string.error_account_unknown, problem.user)
    SetupProblem.CodeExpired -> stringResource(R.string.error_code_expired)
    is SetupProblem.Connection -> stringResource(problem.error.textId(), problem.detail.orEmpty())
}

@StringRes
fun ConfigError.textId(): Int = when (this) {
    ConfigError.NOT_A_FRAME_CODE -> R.string.error_not_a_frame_code
    ConfigError.URL_INVALID -> R.string.error_url_invalid
    ConfigError.URL_NOT_HTTPS -> R.string.error_url_not_https
    ConfigError.USER_MISSING -> R.string.error_user_missing
    ConfigError.PASSWORD_MISSING -> R.string.error_password_missing
    ConfigError.NO_FOLDERS -> R.string.error_no_folders
    ConfigError.FOLDER_INVALID -> R.string.error_folder_invalid
    ConfigError.SOURCE_URL_INVALID -> R.string.error_source_url_invalid
}

@StringRes
fun ConnectionError.textId(): Int = when (this) {
    ConnectionError.UNAUTHORIZED -> R.string.error_unauthorized
    ConnectionError.FOLDER_NOT_FOUND -> R.string.error_folder_not_found
    ConnectionError.UNREACHABLE -> R.string.error_unreachable
    ConnectionError.CERTIFICATE -> R.string.error_certificate
    ConnectionError.SERVER -> R.string.error_server
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R

/** Only there if it leads somewhere; its place stays free, so that no other button moves below the finger. */
@Composable
fun RowScope.PagingButton(@StringRes label: Int, isUsable: Boolean, style: PageStyle, onClick: () -> Unit) {
    if (isUsable) {
        BigButton(stringResource(label), style, onClick, Modifier.weight(1f))
    } else {
        Spacer(Modifier.weight(1f))
    }
}

/** Title of a list; beside it the number of the [page], counted from 0, if there are several. */
@Composable
fun PagedTitle(@StringRes title: Int, page: Int, pageCount: Int, style: PageStyle) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(title), style = style.title)
        if (pageCount > 1) {
            Text(stringResource(R.string.page_number, page + 1, pageCount), style = style.body)
        }
    }
}

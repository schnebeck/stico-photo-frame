// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.R

private val OneLineWidth = 760.dp

/** Fixed, because the frame above must keep its size when the texts change. */
private val TextHeight = 96.dp
private val ButtonHeight = 56.dp
private val BarPadding = 20.dp
private val PartSpacing = 8.dp

/** Says what the frame shows, and controls the demo. */
@Composable
fun DemoBar(
    occasion: DemoOccasion,
    moment: DemoMoment?,
    isPlaying: Boolean,
    player: DemoPlayer,
    onClose: () -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = BarPadding),
    ) {
        if (maxWidth >= OneLineWidth) {
            Row(Modifier.height(TextHeight), verticalAlignment = Alignment.CenterVertically) {
                DemoTexts(occasion, moment, Modifier.weight(1f))
                DemoButtons(occasion, moment, isPlaying, player, onClose)
            }
        } else {
            Column {
                Column(Modifier.height(TextHeight), verticalArrangement = Arrangement.Center) {
                    DemoTexts(occasion, moment, Modifier.fillMaxWidth())
                }
                Row(Modifier.fillMaxWidth().height(ButtonHeight), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    DemoButtons(occasion, moment, isPlaying, player, onClose)
                }
            }
        }
    }
}

@Composable
private fun DemoTexts(occasion: DemoOccasion, moment: DemoMoment?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Column(modifier) {
        if (moment == null) {
            Text(stringResource(R.string.demo_preparing), style = typography.titleLarge)
            return@Column
        }
        val title = stringResource(moment.step.title)
        Row(horizontalArrangement = Arrangement.spacedBy(PartSpacing * 2)) {
            Text(
                text = stringResource(R.string.demo_headline, title, moment.beat.value.resolve()),
                modifier = Modifier.weight(1f, fill = false),
                style = typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (moment.beat.isChosen) {
                Text(stringResource(occasion.chosen), color = colors.primary, style = typography.titleLarge)
            }
        }
        moment.beat.note?.let { note ->
            Text(
                text = note.resolve(),
                color = colors.onSurfaceVariant,
                style = typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DemoButtons(
    occasion: DemoOccasion,
    moment: DemoMoment?,
    isPlaying: Boolean,
    player: DemoPlayer,
    onClose: () -> Unit,
) {
    Row(
        Modifier.padding(start = PartSpacing),
        horizontalArrangement = Arrangement.spacedBy(PartSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (moment != null) {
            val number = moment.tour.stepOf(moment.index) + 1
            Text(
                text = stringResource(R.string.demo_position, number, moment.tour.steps.size),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
            BarButton(R.drawable.ic_previous, R.string.demo_previous, player::onPreviousStep)
            if (isPlaying) {
                BarButton(R.drawable.ic_pause, R.string.action_pause, player::onTogglePlaying)
            } else {
                BarButton(R.drawable.ic_play, R.string.action_play, player::onTogglePlaying)
            }
            BarButton(R.drawable.ic_next, R.string.demo_next, player::onNextStep)
        }
        TextButton(onClick = onClose) { Text(stringResource(occasion.end)) }
    }
}

@Composable
private fun BarButton(icon: Int, label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), stringResource(label), tint = MaterialTheme.colorScheme.onSurface)
    }
}

// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.ui.common.Swipe
import de.schnebeck.photoframe.ui.common.swipes

/** Whether the page shows its buttons. Without them it is a picture among the photos. */
val LocalPageMenu = compositionLocalOf { true }

/**
 * Common division of all pages: the content, below it the buttons, and as the last one always the
 * way back to the photo. On a display in portrait format it has a line of its own. A page without
 * its menu leaves the whole place to the content.
 *
 * [onSwipe] turns the content to what comes before or after and returns whether there was anything. In
 * the [zone], swipes have a meaning of their own.
 */
@Composable
fun PageLayout(
    colors: PageColors,
    onClose: () -> Unit,
    buttons: @Composable RowScope.(PageStyle) -> Unit,
    onSwipe: ((Swipe) -> Boolean)? = null,
    zone: SwipeZone = remember { SwipeZone() },
    content: @Composable (PageStyle) -> Unit,
) {
    val hasMenu = LocalPageMenu.current
    val turn = rememberPageTurn()
    val swiped = onSwipe?.takeIf { hasMenu }?.let { action ->
        { swipe: Swipe -> turn.play(swipe, leadsSomewhere = action(swipe)) }
    }
    // Taps beside the buttons end here and do not reach the photo below the page
    val ground = Modifier
        .fillMaxSize()
        .background(colors.ground)
        .then(zone.page)
        .swipes(isTaken = zone::covers, action = swiped)
        .pointerInput(Unit) { swallowTouches() }
    BoxWithConstraints(ground) {
        val style = remember(maxWidth, maxHeight, colors, hasMenu) {
            PageStyle.of(maxWidth, maxHeight, colors, isPicture = !hasMenu)
        }
        Column(
            Modifier.fillMaxSize().padding(style.padding),
            verticalArrangement = Arrangement.spacedBy(style.gap),
        ) {
            Box(Modifier.fillMaxWidth().weight(1f).then(turn.modifier)) { content(style) }
            if (hasMenu) {
                PageButtons(style, onClose, buttons)
            }
        }
    }
}

@Composable
private fun PageButtons(style: PageStyle, onClose: () -> Unit, buttons: @Composable RowScope.(PageStyle) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(style.gap)) {
        buttons(style)
        if (style.isWide) {
            BackButton(style, onClose, Modifier.weight(1f))
        }
    }
    if (!style.isWide) {
        BackButton(style, onClose, Modifier.fillMaxWidth())
    }
}

/** The way back to the photo. */
@Composable
fun BackButton(style: PageStyle, onClose: () -> Unit, modifier: Modifier) {
    BigButton(
        text = stringResource(R.string.page_back),
        style = style,
        onClick = onClose,
        modifier = modifier,
        icon = CoreR.drawable.ic_photo,
        look = ButtonLook.BACK,
    )
}

suspend fun PointerInputScope.swallowTouches() = awaitEachGesture {
    awaitPointerEvent().changes.forEach { it.consume() }
}

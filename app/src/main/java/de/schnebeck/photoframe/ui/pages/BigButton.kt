// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.pages

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import de.schnebeck.photoframe.ui.theme.FrameColors

private const val TEXT_LINES = 2

enum class ButtonLook {
    PLAIN,

    /** The part of a page that is on display. */
    SELECTED,

    /** The way back to the photo, on every page at the same place and in the same colour. */
    BACK,
}

/** Button with a name in words, high enough for unsteady hands. */
@Composable
fun BigButton(
    text: String,
    style: PageStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    hint: String? = null,
    look: ButtonLook = ButtonLook.PLAIN,
) {
    val color = contentColor(look, style.colors)
    Row(
        modifier.buttonGround(look, style, onClick).heightIn(min = style.buttonHeight).padding(style.gap / 2),
        horizontalArrangement = Arrangement.spacedBy(style.gap / 2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(painterResource(it), null, Modifier.size(style.icon), color) }
        Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
            ButtonText(text, style.button.copy(color = color, textAlign = TextAlign.Center))
            hint?.let { ButtonText(it, style.hint.copy(color = color, textAlign = TextAlign.Center)) }
        }
    }
}

/** Name on a button or a tile, cut after two lines. */
@Composable
fun ButtonText(text: String, style: TextStyle) {
    Text(text, style = style, maxLines = TEXT_LINES, overflow = TextOverflow.Ellipsis)
}

/** Ground of everything that opens or changes something when it is touched; a picture has none. */
fun Modifier.tile(style: PageStyle, onClick: () -> Unit): Modifier =
    if (style.isPicture) this else buttonGround(ButtonLook.PLAIN, style, onClick)

private fun Modifier.buttonGround(look: ButtonLook, style: PageStyle, onClick: () -> Unit): Modifier =
    clip(style.shape)
        .background(groundColor(look, style.colors))
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { selected = look == ButtonLook.SELECTED }

private fun groundColor(look: ButtonLook, colors: PageColors): Color = when (look) {
    ButtonLook.PLAIN -> colors.button
    ButtonLook.SELECTED -> colors.text
    ButtonLook.BACK -> FrameColors.Brass
}

private fun contentColor(look: ButtonLook, colors: PageColors): Color = when (look) {
    ButtonLook.PLAIN -> colors.text
    ButtonLook.SELECTED -> colors.ground
    ButtonLook.BACK -> FrameColors.OnBrass
}

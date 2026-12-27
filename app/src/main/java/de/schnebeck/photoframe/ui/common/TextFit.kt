// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.common

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints

/** The first of [styles] whose text has at most the height [limit], or the last one if none has. */
fun fittingStyle(styles: List<TextStyle>, limit: Int, height: (TextStyle) -> Int): TextStyle =
    styles.firstOrNull { height(it) <= limit } ?: styles.last()

/** Height of [text] in pixels when its lines are [width] pixels long. */
fun TextMeasurer.heightOf(text: String, style: TextStyle, width: Int): Int =
    measure(text, style, constraints = Constraints(maxWidth = width.coerceAtLeast(1))).size.height

/** Height of a single line in pixels, whatever it says. */
fun TextMeasurer.lineHeightOf(style: TextStyle): Int = measure("0", style).size.height

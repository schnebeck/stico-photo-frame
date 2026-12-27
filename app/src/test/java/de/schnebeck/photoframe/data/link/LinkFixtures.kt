// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.PhotoOrientation
import de.schnebeck.photoframe.link.ClientRole
import java.io.File

val anna = ClientRecord("a".repeat(16), "Anna", ClientRole.PARTICIPANT, "1")
val paul = ClientRecord("b".repeat(16), "Paul", ClientRole.MANAGER, "2")
val testConfig = LinkConfig("f".repeat(16), "Frame", listOf(anna, paul))

fun testPhoto(path: String, file: String, isHidden: Boolean = false) = Photo(
    id = path,
    folder = path.substringBeforeLast('/'),
    file = File(file),
    caption = null,
    takenAt = null,
    orientation = PhotoOrientation.LANDSCAPE,
    stats = null,
    isHidden = isHidden,
)

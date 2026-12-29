// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import de.schnebeck.photoframe.link.LinkLayout
import java.text.Normalizer

private const val ROOT = "/"

/**
 * Tells to which chosen folder a file belongs. The folder directly around it goes first, then the nearest
 * one above it that reaches down to its subfolders. [deep] holds the folders that do so.
 */
class FolderTree(folders: Collection<String>, deep: Set<String>) {
    private val chosen = folders.associateBy { it.composed() }
    private val reaching = deep.map { it.composed() }.filter { it in chosen }.toSet()

    /** The chosen folder as it is written in the settings, null if none of them wants the file. */
    fun ownerOf(path: String): String? {
        val parent = parentOf(path.composed())
        chosen[parent]?.let { return it }
        val owner = generateSequence(parent) { folder -> folder.takeIf { it != ROOT }?.let(::parentOf) }
            .firstOrNull { it in reaching }
        return owner?.takeUnless { isPrivate(parent.removePrefix(it)) || isExchange(parent) }?.let(chosen::get)
    }

    /**
     * Describes how far [folder] reaches. The text changes whenever other files belong to the folder although
     * nothing has changed in the cloud.
     */
    fun reachOf(folder: String): String {
        val name = folder.composed()
        if (name !in reaching) {
            return ""
        }
        val inside = chosen.keys.filter { it != name && it.startsWith(name.trimEnd('/') + "/") }.sorted()
        return DEEP_MARK + inside.joinToString("|") { if (it in reaching) it + DEEP_MARK else it }
    }

    /** Names that begin with a dot are hidden in the Nextcloud. */
    private fun isPrivate(subfolders: String): Boolean = subfolders.split('/').any { it.startsWith(".") }

    /** The folder for the exchange with the phones holds small copies of all photos. */
    private fun isExchange(folder: String): Boolean = "$folder/".startsWith("/${LinkLayout.ROOT}/")

    private fun parentOf(path: String): String = path.substringBeforeLast('/').ifEmpty { ROOT }

    /** The same umlaut can be written in two ways; the server uses the short one. */
    private fun String.composed(): String = Normalizer.normalize(this, Normalizer.Form.NFC)

    private companion object {
        const val DEEP_MARK = "+deep"
    }
}

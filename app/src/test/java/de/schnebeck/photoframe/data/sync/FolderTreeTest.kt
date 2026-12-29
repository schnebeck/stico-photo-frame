// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.sync

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FolderTreeTest {
    private val folders = listOf("/Photos", "/Photos/Family", "/Sea")
    private val tree = FolderTree(folders, deep = setOf("/Photos"))

    @Test
    fun `a photo belongs to the nearest folder that wants it`() {
        assertEquals("/Photos", tree.ownerOf("/Photos/1.jpg"))
        assertEquals("/Photos", tree.ownerOf("/Photos/2024/Summer/1.jpg"))
        assertEquals("/Photos/Family", tree.ownerOf("/Photos/Family/1.jpg"))
        assertEquals("/Photos", tree.ownerOf("/Photos/Family/2024/1.jpg"))
        assertNull(tree.ownerOf("/Sea/2024/1.jpg"))
        assertNull(tree.ownerOf("/Photos2/1.jpg"))
    }

    @Test
    fun `hidden folders and the exchange with the phones stay out`() {
        val whole = FolderTree(listOf("/", "/Stico-Photoframe/f/clients/c/photos"), deep = setOf("/"))
        assertEquals("/", whole.ownerOf("/1.jpg"))
        assertEquals("/", whole.ownerOf("/Sea/1.jpg"))
        assertNull(whole.ownerOf("/Sea/.thumbs/1.jpg"))
        assertNull(whole.ownerOf("/Stico-Photoframe/f/catalog/thumbs/1.jpg"))
        val sent = "/Stico-Photoframe/f/clients/c/photos"
        assertEquals(sent, whole.ownerOf("$sent/1.jpg"))
    }

    @Test
    fun `both ways of writing an umlaut mean the same folder`() {
        val typed = "/Ko\u0308ln"
        assertEquals(typed, FolderTree(listOf(typed), emptySet()).ownerOf("/K\u00f6ln/1.jpg"))
    }

    @Test
    fun `the reach changes with the folders inside`() {
        assertEquals("", tree.reachOf("/Sea"))
        assertEquals("+deep/Photos/Family", tree.reachOf("/Photos"))
        assertNotEquals(tree.reachOf("/Photos"), FolderTree(listOf("/Photos"), setOf("/Photos")).reachOf("/Photos"))
        assertNotEquals(tree.reachOf("/Photos"), FolderTree(folders, folders.toSet()).reachOf("/Photos"))
    }
}

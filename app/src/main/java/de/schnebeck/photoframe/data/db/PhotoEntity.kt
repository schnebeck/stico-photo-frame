// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One remote image. [fileName] is null for a file that cannot be decoded as an image. */
@Entity(tableName = "photos", indices = [Index("folder")])
data class PhotoEntity(
    @PrimaryKey
    @ColumnInfo(name = "remote_path")
    val remotePath: String,
    val folder: String,
    val etag: String,
    @ColumnInfo(name = "last_modified")
    val lastModifiedMillis: Long?,
    @ColumnInfo(name = "file_name")
    val fileName: String?,
    val caption: String?,
    /** Local date and time of the exposure in ISO format. */
    @ColumnInfo(name = "taken_at")
    val takenAt: String?,
    /** Size and orientation of the upright picture in the cache. */
    val width: Int,
    val height: Int,
    val orientation: String,
    @ColumnInfo(name = "luma_low")
    val lumaLow: Float?,
    @ColumnInfo(name = "luma_high")
    val lumaHigh: Float?,
    val saturation: Float?,
)

/** State of a remote folder at the end of its last complete sync. */
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey
    val path: String,
    val etag: String,
)

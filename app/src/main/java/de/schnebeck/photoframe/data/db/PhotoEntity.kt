// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One remote photo or video. [fileName] is null for a file the device cannot show. */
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
    /** File of a video beside its first picture; null for a photo. */
    @ColumnInfo(name = "video_name")
    val videoName: String? = null,
    @ColumnInfo(name = "video_millis")
    val videoMillis: Long? = null,
    @ColumnInfo(name = "has_sound", defaultValue = "0")
    val hasSound: Boolean = false,
)

/** Where a photo lies in the cloud, and the chosen folder it belongs to. */
data class PhotoPlace(
    @ColumnInfo(name = "remote_path")
    val remotePath: String,
    val folder: String,
)

/** State of a remote folder at the end of its last complete sync. */
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey
    val path: String,
    val etag: String,
)

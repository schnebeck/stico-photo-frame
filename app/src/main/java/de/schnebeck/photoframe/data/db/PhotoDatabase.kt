// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos WHERE file_name IS NOT NULL ORDER BY taken_at, remote_path")
    fun observeShowable(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE folder = :folder")
    suspend fun inFolder(folder: String): List<PhotoEntity>

    /** Pictures and videos. */
    @Query(
        "SELECT file_name FROM photos WHERE file_name IS NOT NULL " +
            "UNION SELECT video_name FROM photos WHERE video_name IS NOT NULL",
    )
    suspend fun fileNames(): List<String>

    @Upsert
    suspend fun upsert(photo: PhotoEntity)

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int

    @Query("SELECT remote_path, folder FROM photos")
    suspend fun places(): List<PhotoPlace>

    /** Assigns photos to another chosen folder without loading them again. */
    @Query("UPDATE photos SET folder = :folder WHERE remote_path IN (:remotePaths)")
    suspend fun move(remotePaths: List<String>, folder: String)

    @Query("DELETE FROM photos WHERE remote_path IN (:remotePaths)")
    suspend fun delete(remotePaths: List<String>)

    @Query("DELETE FROM photos")
    suspend fun deleteAll()
}

@Dao
interface FolderDao {
    @Query("SELECT etag FROM folders WHERE path = :path")
    suspend fun etag(path: String): String?

    @Upsert
    suspend fun upsert(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE path NOT IN (:paths)")
    suspend fun deleteOutside(paths: List<String>)

    @Query("DELETE FROM folders")
    suspend fun deleteAll()
}

@Database(entities = [PhotoEntity::class, FolderEntity::class], version = 2, exportSchema = false)
abstract class PhotoDatabase : RoomDatabase() {
    abstract fun photos(): PhotoDao

    abstract fun folders(): FolderDao

    companion object {
        private const val FILE_NAME = "photos.db"

        /** Adds the videos and leaves the photos as they are, so that nothing has to be loaded again. */
        private val withVideos = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE photos ADD COLUMN video_name TEXT")
                db.execSQL("ALTER TABLE photos ADD COLUMN video_millis INTEGER")
                db.execSQL("ALTER TABLE photos ADD COLUMN has_sound INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** The database mirrors the server; an unknown schema is rebuilt by the next sync. */
        fun open(context: Context): PhotoDatabase =
            Room.databaseBuilder(context, PhotoDatabase::class.java, FILE_NAME)
                .addMigrations(withVideos)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}

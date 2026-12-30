package com.pointerplay.music.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        CustomTrackOrderEntity::class,
        TrackBackgroundEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PointerPlayDatabase : RoomDatabase() {
    abstract fun pointerPlayDao(): PointerPlayDao
    abstract fun trackBackgroundDao(): TrackBackgroundDao

    companion object {
        @Volatile
        private var INSTANCE: PointerPlayDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_backgrounds` (
                        `trackId` INTEGER NOT NULL,
                        `imagePath` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): PointerPlayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PointerPlayDatabase::class.java,
                    "pointerplay.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

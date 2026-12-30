package com.pointerplay.music.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        CustomTrackOrderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PointerPlayDatabase : RoomDatabase() {
    abstract fun pointerPlayDao(): PointerPlayDao

    companion object {
        @Volatile
        private var INSTANCE: PointerPlayDatabase? = null

        fun getInstance(context: Context): PointerPlayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PointerPlayDatabase::class.java,
                    "pointerplay.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

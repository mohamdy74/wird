package com.wird.quran.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AyahEntity::class,
        TafsirEntity::class,
        BookmarkEntity::class,
        DailyLogEntity::class,
        DownloadedAudioEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WirdDatabase : RoomDatabase() {
    abstract fun wirdDao(): WirdDao

    companion object {
        @Volatile
        private var INSTANCE: WirdDatabase? = null

        fun getInstance(context: Context): WirdDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WirdDatabase::class.java,
                    "wird.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}

package com.grayscroll.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DailyReelCountEntity::class, FocusScheduleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GrayScrollDatabase : RoomDatabase() {
    abstract fun reelCountDao(): ReelCountDao

    companion object {
        @Volatile
        private var INSTANCE: GrayScrollDatabase? = null

        fun getInstance(context: Context): GrayScrollDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GrayScrollDatabase::class.java,
                    "grayscroll.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

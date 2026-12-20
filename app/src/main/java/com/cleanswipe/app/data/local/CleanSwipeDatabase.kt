package com.cleanswipe.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ReviewedPhotoEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CleanSwipeDatabase : RoomDatabase() {
    abstract fun reviewedPhotoDao(): ReviewedPhotoDao

    companion object {
        fun create(context: Context): CleanSwipeDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                CleanSwipeDatabase::class.java,
                "cleanswipe.db"
            ).build()
        }
    }
}

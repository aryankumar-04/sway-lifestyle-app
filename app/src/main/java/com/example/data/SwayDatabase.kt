package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        NoteEntity::class,
        TaskEntity::class,
        EventEntity::class,
        GoalEntity::class,
        FocusSessionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SwayDatabase : RoomDatabase() {
    abstract fun swayDao(): SwayDao

    companion object {
        @Volatile
        private var instance: SwayDatabase? = null

        fun getInstance(context: Context): SwayDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SwayDatabase::class.java,
                    "sway_offline.db",
                ).build().also { instance = it }
            }
        }
    }
}

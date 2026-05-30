package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CardProfile
import com.example.data.model.CloudConfig
import com.example.data.model.SyncLog

@Database(entities = [CardProfile::class, SyncLog::class, CloudConfig::class], version = 3, exportSchema = false)
abstract class ShutterSyncDatabase : RoomDatabase() {

    abstract fun shutterSyncDao(): ShutterSyncDao

    companion object {
        @Volatile
        private var INSTANCE: ShutterSyncDatabase? = null

        fun getDatabase(context: Context): ShutterSyncDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ShutterSyncDatabase::class.java,
                    "shuttersync_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

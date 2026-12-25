package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RecentDocumentEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DocVaultDatabase : RoomDatabase() {
    abstract fun recentDocumentDao(): RecentDocumentDao

    companion object {
        @Volatile
        private var INSTANCE: DocVaultDatabase? = null

        fun getInstance(context: Context): DocVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DocVaultDatabase::class.java,
                    "docvault.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

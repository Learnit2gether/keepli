package com.keepli.android.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [KvItemEntity::class, CategoryEntity::class],
    version = 2,
    exportSchema = false
)
abstract class KeepliDatabase : RoomDatabase() {
    abstract fun kvDao(): KvDao
    abstract fun categoryDao(): CategoryDao
}

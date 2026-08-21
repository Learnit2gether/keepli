package com.keepli.android.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDefault: Boolean,
    val isFavourite: Boolean = false,
    val lastAccessedAt: Long = 0L
)

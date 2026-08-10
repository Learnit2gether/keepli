package com.keepli.android.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kv_items")
data class KvItemEntity(
    @PrimaryKey val id: String,
    val key: String,
    val value: String,
    val category: String,
    val isSecured: Boolean,
    val createdAt: Long
)

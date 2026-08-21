package com.keepli.android.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Category(
    val id: String,
    val name: String,
    val isDefault: Boolean = false,
    val isFavourite: Boolean = false,
    val lastAccessedAt: Long = 0L
)

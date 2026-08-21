package com.keepli.android.data.mapper

import com.keepli.android.data.local.CategoryEntity
import com.keepli.android.data.local.KvItemEntity
import com.keepli.android.domain.model.Category
import com.keepli.android.domain.model.KvItem

fun KvItemEntity.toDomain() = KvItem(
    id = id,
    key = key,
    value = value,
    category = category,
    isSecured = isSecured,
    createdAt = createdAt
)

fun KvItem.toEntity() = KvItemEntity(
    id = id,
    key = key,
    value = value,
    category = category,
    isSecured = isSecured,
    createdAt = createdAt
)

fun CategoryEntity.toDomain() = Category(
    id = id,
    name = name,
    isDefault = isDefault,
    isFavourite = isFavourite,
    lastAccessedAt = lastAccessedAt
)

fun Category.toEntity() = CategoryEntity(
    id = id,
    name = name,
    isDefault = isDefault,
    isFavourite = isFavourite,
    lastAccessedAt = lastAccessedAt
)

package com.keepli.android.data.repository

import com.keepli.android.data.local.KvDao
import com.keepli.android.data.mapper.toDomain
import com.keepli.android.data.mapper.toEntity
import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.repository.KvRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class KvRepositoryImpl @Inject constructor(
    private val kvDao: KvDao
) : KvRepository {
    override fun getAllItems(): Flow<List<KvItem>> {
        return kvDao.getAllItems().map { entities -> entities.map { it.toDomain() } }
    }

    override fun getItemsByCategory(category: String): Flow<List<KvItem>> {
        return kvDao.getItemsByCategory(category).map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun insertItem(item: KvItem) {
        kvDao.insertItem(item.toEntity())
    }

    override suspend fun updateItem(item: KvItem) {
        kvDao.updateItem(item.toEntity())
    }

    override suspend fun deleteItem(itemId: String) {
        kvDao.deleteItem(itemId)
    }

    override suspend fun moveItemCategory(itemId: String, newCategory: String) {
        kvDao.moveItemCategory(itemId, newCategory)
    }
}

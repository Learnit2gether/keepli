package com.keepli.android.data.repository

import com.keepli.android.data.local.KvDao
import com.keepli.android.data.mapper.toDomain
import com.keepli.android.data.mapper.toEntity
import com.keepli.android.data.security.CryptoManager
import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.repository.KvRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class KvRepositoryImpl @Inject constructor(
    private val kvDao: KvDao,
    private val cryptoManager: CryptoManager
) : KvRepository {
    override fun getAllItems(): Flow<List<KvItem>> {
        return kvDao.getAllItems().map { entities ->
            entities.map { entity ->
                val domain = entity.toDomain()
                if (domain.isSecured) {
                    domain.copy(value = cryptoManager.decrypt(domain.value))
                } else {
                    domain
                }
            }
        }
    }

    override fun getItemsByCategory(category: String): Flow<List<KvItem>> {
        return kvDao.getItemsByCategory(category).map { entities ->
            entities.map { entity ->
                val domain = entity.toDomain()
                if (domain.isSecured) {
                    domain.copy(value = cryptoManager.decrypt(domain.value))
                } else {
                    domain
                }
            }
        }
    }

    override suspend fun insertItem(item: KvItem) {
        val finalItem = if (item.isSecured) {
            item.copy(value = cryptoManager.encrypt(item.value))
        } else {
            item
        }
        kvDao.insertItem(finalItem.toEntity())
    }

    override suspend fun updateItem(item: KvItem) {
        val finalItem = if (item.isSecured) {
            item.copy(value = cryptoManager.encrypt(item.value))
        } else {
            item
        }
        kvDao.updateItem(finalItem.toEntity())
    }

    override suspend fun deleteItem(itemId: String) {
        kvDao.deleteItem(itemId)
    }

    override suspend fun moveItemCategory(itemId: String, newCategory: String) {
        kvDao.moveItemCategory(itemId, newCategory)
    }

    override suspend fun reassignCategory(oldCategory: String, newCategory: String) {
        kvDao.reassignCategory(oldCategory, newCategory)
    }

    override suspend fun deleteAllItems() {
        kvDao.deleteAllItems()
    }

    override suspend fun getItemCountByCategory(category: String): Int {
        return kvDao.getItemCountByCategory(category)
    }

    override suspend fun getTotalItemCount(): Int {
        return kvDao.getTotalItemCount()
    }
}

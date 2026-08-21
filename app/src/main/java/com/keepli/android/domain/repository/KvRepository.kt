package com.keepli.android.domain.repository

import com.keepli.android.domain.model.KvItem
import kotlinx.coroutines.flow.Flow

interface KvRepository {
    fun getAllItems(): Flow<List<KvItem>>
    fun getItemsByCategory(category: String): Flow<List<KvItem>>
    suspend fun insertItem(item: KvItem)
    suspend fun updateItem(item: KvItem)
    suspend fun deleteItem(itemId: String)
    suspend fun moveItemCategory(itemId: String, newCategory: String)
    suspend fun reassignCategory(oldCategory: String, newCategory: String)
    suspend fun deleteAllItems()
    suspend fun getItemCountByCategory(category: String): Int
    suspend fun getTotalItemCount(): Int
}

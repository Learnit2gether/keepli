package com.keepli.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KvDao {
    @Query("SELECT * FROM kv_items ORDER BY createdAt DESC")
    fun getAllItems(): Flow<List<KvItemEntity>>

    @Query("SELECT * FROM kv_items WHERE category = :category ORDER BY createdAt DESC")
    fun getItemsByCategory(category: String): Flow<List<KvItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: KvItemEntity): Long

    @Update
    suspend fun updateItem(item: KvItemEntity): Int

    @Query("DELETE FROM kv_items WHERE id = :id")
    suspend fun deleteItem(id: String): Int

    @Query("UPDATE kv_items SET category = :newCategory WHERE id = :id")
    suspend fun moveItemCategory(id: String, newCategory: String): Int

    @Query("UPDATE kv_items SET category = :newCategory WHERE category = :oldCategory")
    suspend fun reassignCategory(oldCategory: String, newCategory: String): Int

    @Query("DELETE FROM kv_items")
    suspend fun deleteAllItems(): Int

    @Query("SELECT COUNT(*) FROM kv_items WHERE category = :category")
    suspend fun getItemCountByCategory(category: String): Int

    @Query("SELECT COUNT(*) FROM kv_items")
    suspend fun getTotalItemCount(): Int
}

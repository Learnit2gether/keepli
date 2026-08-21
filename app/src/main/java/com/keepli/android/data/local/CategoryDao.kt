package com.keepli.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isFavourite DESC, isDefault DESC, name ASC")
    fun getCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
    suspend fun deleteCategory(id: String): Int

    @Query("DELETE FROM categories WHERE name = :name AND isDefault = 0")
    suspend fun deleteCategoryByName(name: String): Int

    @Query("UPDATE categories SET isFavourite = :isFavourite WHERE id = :id")
    suspend fun updateFavourite(id: String, isFavourite: Boolean): Int

    @Query("UPDATE categories SET lastAccessedAt = :timestamp WHERE name = :name")
    suspend fun updateLastAccessedByName(name: String, timestamp: Long): Int

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories(): Int
}

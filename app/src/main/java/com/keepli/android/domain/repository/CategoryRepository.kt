package com.keepli.android.domain.repository

import com.keepli.android.domain.model.Category
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun getCategories(): Flow<List<Category>>
    suspend fun insertCategory(category: Category)
    suspend fun deleteCategory(categoryId: String)
    suspend fun deleteCategoryByName(categoryName: String)
    suspend fun toggleFavourite(categoryId: String, isFavourite: Boolean)
    suspend fun recordCategoryAccess(categoryName: String)
    suspend fun resetDefaultCategories()
}

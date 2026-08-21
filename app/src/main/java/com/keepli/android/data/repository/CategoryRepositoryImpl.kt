package com.keepli.android.data.repository

import com.keepli.android.data.local.CategoryDao
import com.keepli.android.data.local.CategoryEntity
import com.keepli.android.data.mapper.toDomain
import com.keepli.android.data.mapper.toEntity
import com.keepli.android.domain.model.Category
import com.keepli.android.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao
) : CategoryRepository {
    override fun getCategories(): Flow<List<Category>> {
        return categoryDao.getCategories().map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun insertCategory(category: Category) {
        categoryDao.insertCategory(category.toEntity())
    }

    override suspend fun deleteCategory(categoryId: String) {
        categoryDao.deleteCategory(categoryId)
    }

    override suspend fun deleteCategoryByName(categoryName: String) {
        categoryDao.deleteCategoryByName(categoryName)
    }

    override suspend fun toggleFavourite(categoryId: String, isFavourite: Boolean) {
        categoryDao.updateFavourite(categoryId, isFavourite)
    }

    override suspend fun recordCategoryAccess(categoryName: String) {
        categoryDao.updateLastAccessedByName(categoryName, System.currentTimeMillis())
    }

    override suspend fun resetDefaultCategories() {
        categoryDao.deleteAllCategories()
        val defaultCategories = listOf(
            CategoryEntity(id = "cat_gen", name = "General", isDefault = true),
            CategoryEntity(id = "cat_pers", name = "Personal", isDefault = false),
            CategoryEntity(id = "cat_work", name = "Work", isDefault = false),
            CategoryEntity(id = "cat_pass", name = "Passwords", isDefault = false),
            CategoryEntity(id = "cat_fin", name = "Finance", isDefault = false)
        )
        categoryDao.insertCategories(defaultCategories)
    }
}

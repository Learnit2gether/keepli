package com.keepli.android.data.repository

import com.keepli.android.data.local.CategoryDao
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
}

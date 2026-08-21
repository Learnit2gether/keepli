package com.keepli.android.domain.usecase

import com.keepli.android.domain.repository.CategoryRepository
import com.keepli.android.domain.repository.KvRepository
import javax.inject.Inject

class DeleteCategoryUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val kvRepository: KvRepository
) {
    suspend operator fun invoke(categoryId: String, categoryName: String) {
        // First reassign any items from this category to General
        kvRepository.reassignCategory(categoryName, "General")
        // Delete category
        categoryRepository.deleteCategory(categoryId)
    }
}

package com.keepli.android.domain.usecase

import com.keepli.android.domain.model.Category
import com.keepli.android.domain.repository.CategoryRepository
import java.util.UUID
import javax.inject.Inject

class AddCategoryUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository
) {
    suspend operator fun invoke(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotBlank()) {
            val category = Category(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                isDefault = false
            )
            categoryRepository.insertCategory(category)
        }
    }
}

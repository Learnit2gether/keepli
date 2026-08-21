package com.keepli.android.domain.usecase

import com.keepli.android.domain.repository.CategoryRepository
import javax.inject.Inject

class RecordCategoryAccessUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository
) {
    suspend operator fun invoke(categoryName: String) {
        categoryRepository.recordCategoryAccess(categoryName)
    }
}

package com.keepli.android.domain.usecase

import com.keepli.android.domain.repository.CategoryRepository
import javax.inject.Inject

class ToggleCategoryFavouriteUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository
) {
    suspend operator fun invoke(categoryId: String, isFavourite: Boolean) {
        categoryRepository.toggleFavourite(categoryId, isFavourite)
    }
}

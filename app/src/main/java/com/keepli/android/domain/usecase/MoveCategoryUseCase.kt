package com.keepli.android.domain.usecase

import com.keepli.android.domain.repository.KvRepository
import javax.inject.Inject

class MoveCategoryUseCase @Inject constructor(
    private val kvRepository: KvRepository
) {
    suspend operator fun invoke(itemId: String, newCategory: String) {
        if (newCategory.isNotBlank()) {
            kvRepository.moveItemCategory(itemId, newCategory)
        }
    }
}

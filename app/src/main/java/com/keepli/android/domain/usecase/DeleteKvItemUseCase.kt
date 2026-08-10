package com.keepli.android.domain.usecase

import com.keepli.android.domain.repository.KvRepository
import javax.inject.Inject

class DeleteKvItemUseCase @Inject constructor(
    private val kvRepository: KvRepository
) {
    suspend operator fun invoke(itemId: String) {
        kvRepository.deleteItem(itemId)
    }
}

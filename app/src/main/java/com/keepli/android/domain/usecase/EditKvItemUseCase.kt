package com.keepli.android.domain.usecase

import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.repository.KvRepository
import javax.inject.Inject

class EditKvItemUseCase @Inject constructor(
    private val kvRepository: KvRepository
) {
    suspend operator fun invoke(item: KvItem) {
        kvRepository.updateItem(item)
    }
}

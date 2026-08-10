package com.keepli.android.domain.usecase

import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.repository.KvRepository
import javax.inject.Inject

class AddKvItemUseCase @Inject constructor(
    private val kvRepository: KvRepository
) {
    suspend operator fun invoke(key: String, value: String, category: String, isSecured: Boolean) {
        if (value.isBlank()) return
        val finalCategory = category.ifBlank { KvItem.DEFAULT_CATEGORY }
        val finalKey = key.ifBlank { "Untitled Note" }
        val item = KvItem(
            key = finalKey,
            value = value,
            category = finalCategory,
            isSecured = isSecured
        )
        kvRepository.insertItem(item)
    }
}

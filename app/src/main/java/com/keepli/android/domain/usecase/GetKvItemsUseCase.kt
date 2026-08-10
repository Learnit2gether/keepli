package com.keepli.android.domain.usecase

import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.repository.KvRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetKvItemsUseCase @Inject constructor(
    private val kvRepository: KvRepository
) {
    operator fun invoke(category: String, query: String): Flow<List<KvItem>> {
        val flow = if (category == "All" || category.isBlank()) {
            kvRepository.getAllItems()
        } else {
            kvRepository.getItemsByCategory(category)
        }

        return flow.map { items ->
            if (query.isBlank()) {
                items
            } else {
                items.filter { item ->
                    item.key.contains(query, ignoreCase = true) ||
                            item.value.contains(query, ignoreCase = true)
                }
            }
        }
    }
}

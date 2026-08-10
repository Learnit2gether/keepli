package com.keepli.android.ui.mvi

import androidx.compose.runtime.Immutable
import com.keepli.android.domain.model.Category
import com.keepli.android.domain.model.KvItem

@Immutable
data class KeepliUiState(
    val items: List<KvItem> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isDarkMode: Boolean = false,
    val revealedItemIds: Set<String> = emptySet()
)

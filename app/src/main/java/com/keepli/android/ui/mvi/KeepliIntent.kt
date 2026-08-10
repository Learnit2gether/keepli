package com.keepli.android.ui.mvi

import com.keepli.android.domain.model.KvItem

sealed interface KeepliIntent {
    data class AddItem(
        val key: String,
        val value: String,
        val category: String,
        val isSecured: Boolean
    ) : KeepliIntent

    data class EditItem(val item: KvItem) : KeepliIntent
    data class DeleteItem(val itemId: String) : KeepliIntent
    data class MoveItemCategory(val itemId: String, val newCategory: String) : KeepliIntent
    data class SelectCategory(val categoryName: String) : KeepliIntent
    data class AddCategory(val categoryName: String) : KeepliIntent
    data class CopyItemValue(val valueText: String) : KeepliIntent
    data class ToggleSensitiveVisibility(val itemId: String) : KeepliIntent
    data class SearchQueryChanged(val query: String) : KeepliIntent
    object ToggleTheme : KeepliIntent
}

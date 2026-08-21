package com.keepli.android.ui.mvi

import com.keepli.android.domain.model.KvItem

sealed interface KeepliIntent {
    data class SetupMpin(val pin: String, val enableBiometric: Boolean) : KeepliIntent
    data class VerifyMpin(val pin: String) : KeepliIntent
    data object BiometricAuthSuccess : KeepliIntent
    data object OpenFilterSheet : KeepliIntent
    data object CloseFilterSheet : KeepliIntent
    data object OpenSecuritySettings : KeepliIntent
    data object CloseSecuritySettings : KeepliIntent
    data class ToggleBiometric(val enabled: Boolean) : KeepliIntent
    data class ToggleCategoryFavourite(val categoryId: String, val isFavourite: Boolean) : KeepliIntent
    data class DeleteCategory(val categoryId: String, val categoryName: String) : KeepliIntent
    data object WipeVault : KeepliIntent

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
    data object ToggleTheme : KeepliIntent
}

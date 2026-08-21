package com.keepli.android.ui.mvi

import androidx.compose.runtime.Immutable
import com.keepli.android.domain.model.Category
import com.keepli.android.domain.model.KvItem

enum class AuthState {
    SETUP,
    LOCKED,
    UNLOCKED
}

@Immutable
data class KeepliUiState(
    val authState: AuthState = AuthState.LOCKED,
    val remainingAttempts: Int = 3,
    val authErrorMessage: String? = null,
    val isBiometricEnabled: Boolean = false,
    val isFilterSheetOpen: Boolean = false,
    val isSecuritySettingsOpen: Boolean = false,
    val items: List<KvItem> = emptyList(),
    val categories: List<Category> = emptyList(),
    val favouriteCategories: List<Category> = emptyList(),
    val recentCategories: List<Category> = emptyList(),
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isDarkMode: Boolean = false,
    val revealedItemIds: Set<String> = emptySet()
)

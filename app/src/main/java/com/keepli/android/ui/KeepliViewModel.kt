package com.keepli.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepli.android.data.security.SecurityManager
import com.keepli.android.domain.model.Category
import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.usecase.AddCategoryUseCase
import com.keepli.android.domain.usecase.AddKvItemUseCase
import com.keepli.android.domain.usecase.DeleteCategoryUseCase
import com.keepli.android.domain.usecase.DeleteKvItemUseCase
import com.keepli.android.domain.usecase.EditKvItemUseCase
import com.keepli.android.domain.usecase.GetCategoriesUseCase
import com.keepli.android.domain.usecase.GetKvItemsUseCase
import com.keepli.android.domain.usecase.MoveCategoryUseCase
import com.keepli.android.domain.usecase.RecordCategoryAccessUseCase
import com.keepli.android.domain.usecase.ToggleCategoryFavouriteUseCase
import com.keepli.android.ui.mvi.AuthState
import com.keepli.android.ui.mvi.KeepliIntent
import com.keepli.android.ui.mvi.KeepliSideEffect
import com.keepli.android.ui.mvi.KeepliUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class KeepliViewModel @Inject constructor(
    private val getKvItemsUseCase: GetKvItemsUseCase,
    private val addKvItemUseCase: AddKvItemUseCase,
    private val editKvItemUseCase: EditKvItemUseCase,
    private val deleteKvItemUseCase: DeleteKvItemUseCase,
    private val moveCategoryUseCase: MoveCategoryUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val addCategoryUseCase: AddCategoryUseCase,
    private val deleteCategoryUseCase: DeleteCategoryUseCase,
    private val toggleCategoryFavouriteUseCase: ToggleCategoryFavouriteUseCase,
    private val recordCategoryAccessUseCase: RecordCategoryAccessUseCase,
    private val securityManager: SecurityManager
) : ViewModel() {

    private val _authState = MutableStateFlow(
        if (securityManager.isMpinSet()) AuthState.LOCKED else AuthState.SETUP
    )
    private val _remainingAttempts = MutableStateFlow(securityManager.getRemainingAttempts())
    private val _authErrorMessage = MutableStateFlow<String?>(null)
    private val _isFilterSheetOpen = MutableStateFlow(false)
    private val _isSecuritySettingsOpen = MutableStateFlow(false)

    private val _selectedCategory = MutableStateFlow("All")
    private val _searchQuery = MutableStateFlow("")
    private val _isDarkMode = MutableStateFlow(false)
    private val _revealedItemIds = MutableStateFlow<Set<String>>(emptySet())

    private val _sideEffectChannel = Channel<KeepliSideEffect>(Channel.BUFFERED)
    val sideEffect = _sideEffectChannel.receiveAsFlow()

    private val _itemsFlow = combine(_selectedCategory, _searchQuery) { category, query ->
        category to query
    }.flatMapLatest { (category, query) ->
        getKvItemsUseCase(category, query)
    }

    private val _categoriesFlow = getCategoriesUseCase()

    val uiState: StateFlow<KeepliUiState> = combine(
        _itemsFlow,
        _categoriesFlow,
        _selectedCategory,
        _searchQuery,
        _isDarkMode,
        _revealedItemIds,
        _authState,
        _remainingAttempts,
        _authErrorMessage,
        _isFilterSheetOpen,
        _isSecuritySettingsOpen
    ) { args ->
        val items = args[0] as List<KvItem>
        val categories = args[1] as List<Category>
        val selectedCategory = args[2] as String
        val searchQuery = args[3] as String
        val isDarkMode = args[4] as Boolean
        val revealedItemIds = args[5] as Set<String>
        val authState = args[6] as AuthState
        val remainingAttempts = args[7] as Int
        val authErrorMessage = args[8] as String?
        val isFilterSheetOpen = args[9] as Boolean
        val isSecuritySettingsOpen = args[10] as Boolean

        val favouriteCategories = categories.filter { it.isFavourite }.sortedBy { it.name }
        val recentCategories = categories
            .filter { !it.isFavourite }
            .sortedByDescending { it.lastAccessedAt }
            .take(4)
            .sortedBy { it.name } // Stable positioning

        KeepliUiState(
            authState = authState,
            remainingAttempts = remainingAttempts,
            authErrorMessage = authErrorMessage,
            isBiometricEnabled = securityManager.isBiometricEnabled(),
            isFilterSheetOpen = isFilterSheetOpen,
            isSecuritySettingsOpen = isSecuritySettingsOpen,
            items = items,
            categories = categories,
            favouriteCategories = favouriteCategories,
            recentCategories = recentCategories,
            selectedCategory = selectedCategory,
            searchQuery = searchQuery,
            isDarkMode = isDarkMode,
            revealedItemIds = revealedItemIds,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeepliUiState(
            authState = if (securityManager.isMpinSet()) AuthState.LOCKED else AuthState.SETUP,
            remainingAttempts = securityManager.getRemainingAttempts(),
            isBiometricEnabled = securityManager.isBiometricEnabled()
        )
    )

    fun isBiometricEnabled(): Boolean = securityManager.isBiometricEnabled()

    fun changeMpin(currentPin: String, newPin: String): Boolean {
        return securityManager.changeMpin(currentPin, newPin)
    }

    fun processIntent(intent: KeepliIntent) {
        viewModelScope.launch {
            when (intent) {
                is KeepliIntent.SetupMpin -> {
                    securityManager.setupMpin(intent.pin, intent.enableBiometric)
                    _remainingAttempts.value = 3
                    _authErrorMessage.value = null
                    _authState.value = AuthState.UNLOCKED
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Offline Master PIN configured! Vault unlocked."))
                }
                is KeepliIntent.VerifyMpin -> {
                    when (val result = securityManager.verifyMpin(intent.pin)) {
                        is SecurityManager.VerifyResult.Success -> {
                            _remainingAttempts.value = 3
                            _authErrorMessage.value = null
                            _authState.value = AuthState.UNLOCKED
                            _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Vault unlocked!"))
                        }
                        is SecurityManager.VerifyResult.IncorrectPin -> {
                            _remainingAttempts.value = result.remainingAttempts
                            _authErrorMessage.value = "Incorrect PIN. ${result.remainingAttempts} attempts remaining."
                        }
                        is SecurityManager.VerifyResult.WipedDueToMaxFailures -> {
                            _remainingAttempts.value = 3
                            _authErrorMessage.value = null
                            _authState.value = AuthState.SETUP
                            _selectedCategory.value = "All"
                            _sideEffectChannel.send(
                                KeepliSideEffect.ShowSnackbar("⚠️ 3 failed attempts reached! All vault data was wiped for privacy.")
                            )
                        }
                        is SecurityManager.VerifyResult.NoMpinSet -> {
                            _authState.value = AuthState.SETUP
                        }
                    }
                }
                is KeepliIntent.BiometricAuthSuccess -> {
                    securityManager.onBiometricAuthSuccess()
                    _remainingAttempts.value = 3
                    _authErrorMessage.value = null
                    _authState.value = AuthState.UNLOCKED
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Biometric authentication successful!"))
                }
                is KeepliIntent.OpenFilterSheet -> {
                    _isFilterSheetOpen.value = true
                }
                is KeepliIntent.CloseFilterSheet -> {
                    _isFilterSheetOpen.value = false
                }
                is KeepliIntent.OpenSecuritySettings -> {
                    _isSecuritySettingsOpen.value = true
                }
                is KeepliIntent.CloseSecuritySettings -> {
                    _isSecuritySettingsOpen.value = false
                }
                is KeepliIntent.ToggleBiometric -> {
                    securityManager.setBiometricEnabled(intent.enabled)
                    _sideEffectChannel.send(
                        KeepliSideEffect.ShowSnackbar(
                            if (intent.enabled) "Biometric unlock enabled" else "Biometric unlock disabled"
                        )
                    )
                }
                is KeepliIntent.ToggleCategoryFavourite -> {
                    toggleCategoryFavouriteUseCase(intent.categoryId, intent.isFavourite)
                }
                is KeepliIntent.DeleteCategory -> {
                    deleteCategoryUseCase(intent.categoryId, intent.categoryName)
                    if (_selectedCategory.value == intent.categoryName) {
                        _selectedCategory.value = "All"
                    }
                    _sideEffectChannel.send(
                        KeepliSideEffect.ShowSnackbar("Folder '${intent.categoryName}' deleted. Notes moved to General.")
                    )
                }
                is KeepliIntent.WipeVault -> {
                    securityManager.wipeAllVaultData()
                    _authState.value = AuthState.SETUP
                    _selectedCategory.value = "All"
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Vault wiped successfully."))
                }
                is KeepliIntent.AddItem -> {
                    addKvItemUseCase(intent.key, intent.value, intent.category, intent.isSecured)
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Item saved to ${intent.category.ifBlank { "General" }}"))
                }
                is KeepliIntent.EditItem -> {
                    editKvItemUseCase(intent.item)
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Item updated"))
                }
                is KeepliIntent.DeleteItem -> {
                    deleteKvItemUseCase(intent.itemId)
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Item deleted"))
                }
                is KeepliIntent.MoveItemCategory -> {
                    moveCategoryUseCase(intent.itemId, intent.newCategory)
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Moved to ${intent.newCategory}"))
                }
                is KeepliIntent.SelectCategory -> {
                    _selectedCategory.value = intent.categoryName
                    if (intent.categoryName != "All") {
                        recordCategoryAccessUseCase(intent.categoryName)
                    }
                }
                is KeepliIntent.AddCategory -> {
                    addCategoryUseCase(intent.categoryName)
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Category '${intent.categoryName}' created"))
                }
                is KeepliIntent.CopyItemValue -> {
                    _sideEffectChannel.send(KeepliSideEffect.CopyToClipboard(intent.valueText))
                    _sideEffectChannel.send(KeepliSideEffect.ShowSnackbar("Copied to clipboard!"))
                }
                is KeepliIntent.ToggleSensitiveVisibility -> {
                    val current = _revealedItemIds.value
                    if (current.contains(intent.itemId)) {
                        _revealedItemIds.value = current - intent.itemId
                    } else {
                        _revealedItemIds.value = current + intent.itemId
                    }
                }
                is KeepliIntent.SearchQueryChanged -> {
                    _searchQuery.value = intent.query
                }
                is KeepliIntent.ToggleTheme -> {
                    _isDarkMode.value = !_isDarkMode.value
                }
            }
        }
    }
}

package com.keepli.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepli.android.domain.model.Category
import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.usecase.AddCategoryUseCase
import com.keepli.android.domain.usecase.AddKvItemUseCase
import com.keepli.android.domain.usecase.DeleteKvItemUseCase
import com.keepli.android.domain.usecase.EditKvItemUseCase
import com.keepli.android.domain.usecase.GetCategoriesUseCase
import com.keepli.android.domain.usecase.GetKvItemsUseCase
import com.keepli.android.domain.usecase.MoveCategoryUseCase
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
    private val addCategoryUseCase: AddCategoryUseCase
) : ViewModel() {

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
        _revealedItemIds
    ) { flows ->
        KeepliUiState(
            items = flows[0] as List<KvItem>,
            categories = flows[1] as List<Category>,
            selectedCategory = flows[2] as String,
            searchQuery = flows[3] as String,
            isDarkMode = flows[4] as Boolean,
            revealedItemIds = flows[5] as Set<String>,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeepliUiState()
    )

    fun processIntent(intent: KeepliIntent) {
        viewModelScope.launch {
            when (intent) {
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

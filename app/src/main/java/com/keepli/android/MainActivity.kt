package com.keepli.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.cp.ares.category.AresCategoryChips
import com.cp.ares.dialog.AresEditItemDialog
import com.cp.ares.listitem.AresKvReadOnlyItem
import com.cp.ares.textfield.AresKvTextField
import com.keepli.android.domain.model.KvItem
import com.keepli.android.ui.KeepliViewModel
import com.keepli.android.ui.mvi.KeepliIntent
import com.keepli.android.ui.mvi.KeepliSideEffect
import com.keepli.android.ui.theme.KeepliTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: KeepliViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }
            val context = LocalContext.current
            var editingItem by remember { mutableStateOf<KvItem?>(null) }

            LaunchedEffect(Unit) {
                viewModel.sideEffect.collect { effect ->
                    when (effect) {
                        is KeepliSideEffect.ShowSnackbar -> {
                            snackbarHostState.showSnackbar(effect.message)
                        }
                        is KeepliSideEffect.CopyToClipboard -> {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Keepli Copied Text", effect.text)
                            clipboard.setPrimaryClip(clip)
                        }
                    }
                }
            }

            KeepliTheme(darkTheme = uiState.isDarkMode) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        KeepliTopAppBar(
                            isDarkMode = uiState.isDarkMode,
                            searchQuery = uiState.searchQuery,
                            onSearchQueryChanged = { viewModel.processIntent(KeepliIntent.SearchQueryChanged(it)) },
                            onToggleTheme = { viewModel.processIntent(KeepliIntent.ToggleTheme) }
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AresCategoryChips(
                            categories = uiState.categories.map { it.name },
                            selectedCategory = uiState.selectedCategory,
                            onCategorySelected = { viewModel.processIntent(KeepliIntent.SelectCategory(it)) },
                            onAddCategoryRequested = { viewModel.processIntent(KeepliIntent.AddCategory(it)) }
                        )

                        AresKvTextField(
                            currentCategory = if (uiState.selectedCategory == "All") "General" else uiState.selectedCategory,
                            onAddItem = { key, value, category, isSecured ->
                                viewModel.processIntent(KeepliIntent.AddItem(key, value, category, isSecured))
                            }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        AnimatedVisibility(
                            visible = uiState.items.isNotEmpty(),
                            enter = fadeIn() + slideInVertically(),
                            exit = fadeOut() + slideOutVertically()
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = uiState.items,
                                    key = { it.id }
                                ) { item ->
                                    val isRevealed = uiState.revealedItemIds.contains(item.id)
                                    AresKvReadOnlyItem(
                                        keyText = item.key,
                                        valueText = item.value,
                                        categoryName = item.category,
                                        isInitiallySecured = item.isSecured,
                                        isRevealed = isRevealed,
                                        categories = uiState.categories.map { it.name },
                                        onCopyTriggered = { viewModel.processIntent(KeepliIntent.CopyItemValue(item.value)) },
                                        onDeleteConfirmed = { viewModel.processIntent(KeepliIntent.DeleteItem(item.id)) },
                                        onEditClick = { editingItem = item },
                                        onToggleReveal = { viewModel.processIntent(KeepliIntent.ToggleSensitiveVisibility(item.id)) },
                                        onMoveCategory = { newCategory ->
                                            viewModel.processIntent(KeepliIntent.MoveItemCategory(item.id, newCategory))
                                        }
                                    )
                                }
                            }
                        }

                        if (uiState.items.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (uiState.searchQuery.isNotBlank()) "No items match '${uiState.searchQuery}'" else "No saved items in this category",
                                    color = Color.Gray,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                editingItem?.let { item ->
                    AresEditItemDialog(
                        initialKey = item.key,
                        initialValue = item.value,
                        initialCategory = item.category,
                        initialIsSecured = item.isSecured,
                        categories = uiState.categories.map { it.name },
                        onDismiss = { editingItem = null },
                        onConfirm = { key, value, category, isSecured ->
                            val updated = item.copy(
                                key = key,
                                value = value,
                                category = category,
                                isSecured = isSecured
                            )
                            viewModel.processIntent(KeepliIntent.EditItem(updated))
                            editingItem = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun KeepliTopAppBar(
    isDarkMode: Boolean,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onToggleTheme: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 44.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF10B981)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Keepli",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF10B981)
                )
                Text(
                    text = "Secure Key-Value Vault",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme",
                    tint = if (isDarkMode) Color(0xFFF59E0B) else Color(0xFF4B5563)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = { Text("Search key or value...", fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
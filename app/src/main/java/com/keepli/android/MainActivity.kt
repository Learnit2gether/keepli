package com.keepli.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.cp.ares.category.AresCategoryChips
import com.cp.ares.category.AresCategoryDisplayItem
import com.cp.ares.category.AresChipItem
import com.cp.ares.category.AresFolderFilterSheet
import com.cp.ares.dialog.AresEditItemDialog
import com.cp.ares.listitem.AresKvReadOnlyItem
import com.cp.ares.textfield.AresKvTextField
import com.keepli.android.domain.model.KvItem
import com.keepli.android.ui.KeepliViewModel
import com.keepli.android.ui.auth.LockMpinScreen
import com.keepli.android.ui.auth.OfflineAppBadge
import com.keepli.android.ui.auth.SecuritySettingsDialog
import com.keepli.android.ui.auth.SetupMpinScreen
import com.keepli.android.ui.mvi.AuthState
import com.keepli.android.ui.mvi.KeepliIntent
import com.keepli.android.ui.mvi.KeepliSideEffect
import com.keepli.android.ui.theme.KeepliTheme
import dagger.hilt.android.AndroidEntryPoint

@OptIn(ExperimentalMaterial3Api::class)
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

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
            var showOfflineInfoDialog by remember { mutableStateOf(false) }

            val isBiometricSupported = remember {
                val biometricManager = BiometricManager.from(context)
                biometricManager.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
                ) == BiometricManager.BIOMETRIC_SUCCESS
            }

            fun triggerBiometricPrompt() {
                if (!isBiometricSupported) return
                val executor = ContextCompat.getMainExecutor(this@MainActivity)
                val biometricPrompt = BiometricPrompt(
                    this@MainActivity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            viewModel.processIntent(KeepliIntent.BiometricAuthSuccess)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            super.onAuthenticationError(errorCode, errString)
                        }
                    }
                )

                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock Keepli Vault")
                    .setSubtitle("Authenticate with biometric credential")
                    .setNegativeButtonText("Use PIN")
                    .build()

                biometricPrompt.authenticate(promptInfo)
            }

            LaunchedEffect(uiState.authState) {
                if (uiState.authState == AuthState.LOCKED && uiState.isBiometricEnabled && isBiometricSupported) {
                    triggerBiometricPrompt()
                }
            }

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
                        is KeepliSideEffect.TriggerBiometricPrompt -> {
                            triggerBiometricPrompt()
                        }
                    }
                }
            }

            KeepliTheme(darkTheme = uiState.isDarkMode) {
                when (uiState.authState) {
                    AuthState.SETUP -> {
                        SetupMpinScreen(
                            isBiometricSupported = isBiometricSupported,
                            onMpinConfigured = { pin, enableBio ->
                                viewModel.processIntent(KeepliIntent.SetupMpin(pin, enableBio))
                            }
                        )
                    }

                    AuthState.LOCKED -> {
                        LockMpinScreen(
                            remainingAttempts = uiState.remainingAttempts,
                            isBiometricEnabled = uiState.isBiometricEnabled && isBiometricSupported,
                            errorMessage = uiState.authErrorMessage,
                            onVerifyPin = { pin ->
                                viewModel.processIntent(KeepliIntent.VerifyMpin(pin))
                            },
                            onTriggerBiometric = {
                                triggerBiometricPrompt()
                            }
                        )
                    }

                    AuthState.UNLOCKED -> {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                KeepliTopAppBar(
                                    isDarkMode = uiState.isDarkMode,
                                    searchQuery = uiState.searchQuery,
                                    onSearchQueryChanged = { viewModel.processIntent(KeepliIntent.SearchQueryChanged(it)) },
                                    onToggleTheme = { viewModel.processIntent(KeepliIntent.ToggleTheme) },
                                    onOfflineBadgeClick = { showOfflineInfoDialog = true },
                                    onOpenFilterSheet = { viewModel.processIntent(KeepliIntent.OpenFilterSheet) },
                                    onOpenSecuritySettings = { viewModel.processIntent(KeepliIntent.OpenSecuritySettings) }
                                )
                            }
                        ) { innerPadding ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                AresCategoryChips(
                                    favouriteCategories = uiState.favouriteCategories.map {
                                        AresChipItem(id = it.id, name = it.name, isFavourite = true)
                                    },
                                    recentCategories = uiState.recentCategories.map {
                                        AresChipItem(id = it.id, name = it.name, isFavourite = false)
                                    },
                                    selectedCategory = uiState.selectedCategory,
                                    onCategorySelected = { viewModel.processIntent(KeepliIntent.SelectCategory(it)) }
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

                        if (uiState.isFilterSheetOpen) {
                            AresFolderFilterSheet(
                                categories = uiState.categories.map {
                                    AresCategoryDisplayItem(
                                        id = it.id,
                                        name = it.name,
                                        isDefault = it.isDefault,
                                        isFavourite = it.isFavourite
                                    )
                                },
                                selectedCategory = uiState.selectedCategory,
                                onSelectCategory = {
                                    viewModel.processIntent(KeepliIntent.SelectCategory(it))
                                    viewModel.processIntent(KeepliIntent.CloseFilterSheet)
                                },
                                onToggleFavourite = { id, fav ->
                                    viewModel.processIntent(KeepliIntent.ToggleCategoryFavourite(id, fav))
                                },
                                onDeleteCategory = { id, name ->
                                    viewModel.processIntent(KeepliIntent.DeleteCategory(id, name))
                                },
                                onAddCategory = { name ->
                                    viewModel.processIntent(KeepliIntent.AddCategory(name))
                                },
                                onDismiss = {
                                    viewModel.processIntent(KeepliIntent.CloseFilterSheet)
                                }
                            )
                        }

                        if (uiState.isSecuritySettingsOpen) {
                            SecuritySettingsDialog(
                                isBiometricEnabled = uiState.isBiometricEnabled,
                                isBiometricSupported = isBiometricSupported,
                                onToggleBiometric = {
                                    viewModel.processIntent(KeepliIntent.ToggleBiometric(it))
                                },
                                onChangeMpin = { currentPin, newPin ->
                                    viewModel.changeMpin(currentPin, newPin)
                                },
                                onWipeVaultRequested = {
                                    viewModel.processIntent(KeepliIntent.WipeVault)
                                },
                                onDismiss = {
                                    viewModel.processIntent(KeepliIntent.CloseSecuritySettings)
                                }
                            )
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

                        if (showOfflineInfoDialog) {
                            AlertDialog(
                                onDismissRequest = { showOfflineInfoDialog = false },
                                icon = { Icon(Icons.Default.CloudOff, contentDescription = null, tint = Color(0xFF10B981)) },
                                title = { Text("100% Offline Vault", fontWeight = FontWeight.Bold) },
                                text = {
                                    Column {
                                        Text(
                                            text = "Keepli never accesses the internet or sends any data externally.",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "• All keys and notes are saved exclusively on this device.\n• Secured items are encrypted locally with 256-bit AES-GCM.\n• No account, no cloud servers, no tracking.\n• If login fails 3 times, all local data is erased automatically for your privacy.",
                                            fontSize = 13.sp,
                                            color = Color(0xFF4B5563)
                                        )
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = { showOfflineInfoDialog = false },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                    ) {
                                        Text("Understood")
                                    }
                                }
                            )
                        }
                    }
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
    onToggleTheme: () -> Unit,
    onOfflineBadgeClick: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onOpenSecuritySettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 44.dp, bottom = 6.dp)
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

            // In-app Offline Feature Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFECFDF5))
                    .clickable(onClick = onOfflineBadgeClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = "Offline Vault",
                        tint = Color(0xFF059669),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Offline",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF065F46)
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Security & MPIN Settings Button
            IconButton(onClick = onOpenSecuritySettings) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Security Settings",
                    tint = Color(0xFF4F46E5),
                    modifier = Modifier.size(22.dp)
                )
            }

            // Dark mode toggle button
            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme",
                    tint = if (isDarkMode) Color(0xFFF59E0B) else Color(0xFF4B5563)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Fixed Search Bar with Integrated Folder Filter Button and Quick Clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Search",
                                tint = Color.Gray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF10B981),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                ),
                modifier = Modifier.weight(1f)
            )

            // Folders Filter Button (Fixed Position)
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFEEF2FF))
                    .clickable(onClick = onOpenFilterSheet),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Folders Filter",
                    tint = Color(0xFF4F46E5),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
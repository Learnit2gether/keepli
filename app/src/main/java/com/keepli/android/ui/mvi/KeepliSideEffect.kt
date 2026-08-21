package com.keepli.android.ui.mvi

sealed interface KeepliSideEffect {
    data class ShowSnackbar(val message: String) : KeepliSideEffect
    data class CopyToClipboard(val text: String) : KeepliSideEffect
    data object TriggerBiometricPrompt : KeepliSideEffect
}

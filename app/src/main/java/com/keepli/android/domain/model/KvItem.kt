package com.keepli.android.domain.model

import androidx.compose.runtime.Immutable
import java.util.UUID

@Immutable
data class KvItem(
    val id: String = UUID.randomUUID().toString(),
    val key: String,
    val value: String,
    val category: String = DEFAULT_CATEGORY,
    val isSecured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_CATEGORY = "General"
    }
}

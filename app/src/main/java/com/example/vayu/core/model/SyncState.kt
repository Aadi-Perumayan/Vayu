package com.example.vayu.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class SyncState(
    val isScanning: Boolean = false,
    val hasCompletedInitialSync: Boolean = false,
    val skippedUnsupportedCount: Int = 0,
    val errorMessage: String? = null,
)

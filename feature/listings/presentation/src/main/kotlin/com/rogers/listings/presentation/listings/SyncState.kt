package com.rogers.listings.presentation.listings

import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.presentation.UiText

data class SyncState(
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val error: UiText? = null,
    val pendingUploadCount: Int = 0
)
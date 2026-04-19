package com.rogers.listings.presentation.listings

import com.rogers.core.domain.model.ListingCategory
import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.presentation.UiText

data class ListingsState(
    val listings: List<ListingUi> = emptyList(),
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val error: UiText? = null,
    val selectedCategory: ListingCategory? = null,
    val searchQuery: String = "",
    val pendingUploadCount: Int = 0,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val showFavoritesOnly: Boolean = false
) {
    val isEmpty: Boolean get() = listings.isEmpty() && !isLoading
}
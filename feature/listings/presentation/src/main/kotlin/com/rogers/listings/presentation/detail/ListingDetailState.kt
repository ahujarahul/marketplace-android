package com.rogers.listings.presentation.detail

import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.presentation.UiText

data class ListingDetailState(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val formattedPrice: String = "",
    val category: String = "",
    val sellerName: String = "",
    val imageUrls: List<String> = emptyList(),
    val location: String = "",
    val formattedDate: String = "",
    val isFavorite: Boolean = false,
    val isPendingUpload: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val isLoading: Boolean = true,
    val error: UiText? = null
)
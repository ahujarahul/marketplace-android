package com.rogers.listings.domain.model

import com.rogers.core.domain.model.ListingCategory
import com.rogers.core.domain.model.SyncStatus

/**
 * Core domain model for a marketplace listing.
 */
data class Listing(
    val id: String,
    val title: String,
    val description: String,
    val price: Double,
    val category: ListingCategory,
    val sellerId: String,
    val sellerName: String,
    val imageUrls: List<String>,
    val location: String,
    val createdAt: Long,           // epoch millis
    val updatedAt: Long,           // epoch millis — used for last-write-wins conflict resolution
    val isFavorite: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val isPendingUpload: Boolean = false  // true when created offline, not yet synced
)

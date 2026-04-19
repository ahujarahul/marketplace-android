package com.rogers.listings.presentation.listings

import com.rogers.core.domain.model.SyncStatus
import com.rogers.listings.domain.model.Listing
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Presentation-layer model derived from [com.rogers.listings.domain.model.Listing].
 * All formatting (price, date) happens here in the ViewModel — never in the composable.
 */
data class ListingUi(
    val id: String,
    val title: String,
    val description: String,
    val formattedPrice: String,     // e.g. "$1,299.00"
    val category: String,           // display name
    val sellerName: String,
    val primaryImageUrl: String,    // first image or empty
    val location: String,
    val formattedDate: String,      // e.g. "Apr 12, 2026"
    val isFavorite: Boolean,
    val isPendingUpload: Boolean,
    val syncStatus: SyncStatus
)

private val priceFormat = NumberFormat.getCurrencyInstance(Locale.CANADA)
private val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
fun Listing.toUi() = ListingUi(
    id = id,
    title = title,
    description = description,
    formattedPrice = priceFormat.format(price),
    category = category.displayName,
    sellerName = sellerName,
    primaryImageUrl = imageUrls.firstOrNull() ?: "",
    location = location,
    formattedDate = dateFormat.format(Date(createdAt)),
    isFavorite = isFavorite,
    isPendingUpload = isPendingUpload,
    syncStatus = syncStatus
)

package com.rogers.createlisting.domain.model

import com.rogers.core.domain.model.ListingCategory

/**
 * Input model for creating a new listing.
 * Distinct from [Listing] — it has no id/timestamps (assigned by the system) and
 * carries the raw local image URI paths rather than remote URLs.
 */
data class NewListing(
    val title: String,
    val description: String,
    val price: Double,
    val category: ListingCategory,
    val location: String,
    val localImageUris: List<String> = emptyList()  // file:// or content:// URIs from camera/picker
)


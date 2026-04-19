package com.rogers.listings.presentation.listings

import com.rogers.core.domain.model.ListingCategory

data class FilterState(
    val searchQuery: String = "",
    val selectedCategory: ListingCategory? = null,
    val showFavoritesOnly: Boolean = false
)
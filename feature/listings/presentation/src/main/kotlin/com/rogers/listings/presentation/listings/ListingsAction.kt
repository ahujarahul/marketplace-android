package com.rogers.listings.presentation.listings

import com.rogers.core.domain.model.ListingCategory

sealed interface ListingsAction {
    data object OnRefresh : ListingsAction
    data object OnRetry : ListingsAction
    data class OnListingClick(val listingId: String) : ListingsAction
    data class OnToggleFavorite(val listingId: String) : ListingsAction
    data class OnSearchQueryChange(val query: String) : ListingsAction
    data class OnCategorySelected(val category: ListingCategory?) : ListingsAction
    data object OnToggleFavoritesFilter : ListingsAction
    data object OnCreateListingClick : ListingsAction
    data object OnErrorDismissed : ListingsAction
}
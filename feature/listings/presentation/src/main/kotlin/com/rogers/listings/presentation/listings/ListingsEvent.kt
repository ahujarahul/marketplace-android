package com.rogers.listings.presentation.listings

import com.rogers.core.presentation.UiText

sealed interface ListingsEvent {
    data class NavigateToDetail(val listingId: String) : ListingsEvent
    data object NavigateToCreateListing : ListingsEvent
    data class ShowSnackbar(val message: UiText) : ListingsEvent
}
package com.rogers.listings.presentation.detail

sealed interface ListingDetailAction {
    data object OnBack : ListingDetailAction
    data object OnToggleFavorite : ListingDetailAction
    data object OnErrorDismissed : ListingDetailAction
}
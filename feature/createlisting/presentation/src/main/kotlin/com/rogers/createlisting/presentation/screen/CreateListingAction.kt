package com.rogers.createlisting.presentation.screen

import com.rogers.core.domain.model.ListingCategory

sealed interface CreateListingAction {
    data object OnBack : CreateListingAction
    data class OnTitleChange(val value: String) : CreateListingAction
    data class OnDescriptionChange(val value: String) : CreateListingAction
    data class OnPriceChange(val value: String) : CreateListingAction
    data class OnCategoryChange(val category: ListingCategory) : CreateListingAction
    data class OnLocationChange(val value: String) : CreateListingAction
    data class OnImagePicked(val uri: String) : CreateListingAction
    data class OnImageRemoved(val uri: String) : CreateListingAction
    data object OnSubmit : CreateListingAction
}
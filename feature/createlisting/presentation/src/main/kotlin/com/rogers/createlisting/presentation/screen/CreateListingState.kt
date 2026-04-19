package com.rogers.createlisting.presentation.screen

import com.rogers.core.domain.model.ListingCategory
import com.rogers.core.presentation.UiText

data class CreateListingState(
    val title: String = "",
    val description: String = "",
    val priceText: String = "",
    val category: ListingCategory = ListingCategory.OTHER,
    val location: String = "",
    val imageUris: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val titleError: UiText? = null,
    val descriptionError: UiText? = null,
    val priceError: UiText? = null,
    val locationError: UiText? = null,
    val generalError: UiText? = null
)
package com.rogers.createlisting.presentation.screen

import com.rogers.core.presentation.UiText

sealed interface CreateListingEvent {
    data object NavigateBack : CreateListingEvent
    data object ListingCreatedSuccess : CreateListingEvent
    data class ShowSnackbar(val message: UiText) : CreateListingEvent
}
package com.rogers.listings.presentation.detail

import com.rogers.core.presentation.UiText

sealed interface ListingDetailEvent {
    data object NavigateBack : ListingDetailEvent
    data class ShowSnackbar(val message: UiText) : ListingDetailEvent
}
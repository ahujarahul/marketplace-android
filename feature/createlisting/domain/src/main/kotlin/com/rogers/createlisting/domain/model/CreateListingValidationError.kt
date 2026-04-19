package com.rogers.createlisting.domain.model

import com.rogers.core.domain.result.Error

/**
 * Validation errors for the create-listing form.
 * Each field validates independently — the first failing rule wins.
 */
enum class CreateListingValidationError : Error {
    TITLE_BLANK,
    TITLE_TOO_LONG,
    DESCRIPTION_BLANK,
    PRICE_INVALID,      // zero, negative, or non-numeric
    LOCATION_BLANK,
}
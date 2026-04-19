package com.rogers.createlisting.domain.usecase

import com.rogers.core.domain.result.EmptyResult
import com.rogers.core.domain.result.Result
import com.rogers.createlisting.domain.model.CreateListingValidationError
import com.rogers.createlisting.domain.model.NewListing
import javax.inject.Inject

/**
 * Validates a [NewListing] before it is passed to the repository.
 * Returns the first validation error found, or [Result.Success] if all rules pass.
 *
 * Rules:
 *  - Title must not be blank and must be ≤ 100 characters.
 *  - Description must not be blank.
 *  - Price must be > 0.
 *  - Location must not be blank.
 */
class ValidateNewListingUseCase @Inject constructor() {

    operator fun invoke(listing: NewListing): EmptyResult<CreateListingValidationError> {
        if (listing.title.isBlank())
            return Result.Error(CreateListingValidationError.TITLE_BLANK)

        if (listing.title.length > 100)
            return Result.Error(CreateListingValidationError.TITLE_TOO_LONG)

        if (listing.description.isBlank())
            return Result.Error(CreateListingValidationError.DESCRIPTION_BLANK)

        if (listing.price <= 0.0)
            return Result.Error(CreateListingValidationError.PRICE_INVALID)

        if (listing.location.isBlank())
            return Result.Error(CreateListingValidationError.LOCATION_BLANK)

        return Result.Success(Unit)
    }
}

package com.rogers.createlisting.domain.repository

import com.rogers.core.domain.error.DataError
import com.rogers.core.domain.result.EmptyResult
import com.rogers.createlisting.domain.model.NewListing

/**
 * Contract for persisting a new marketplace listing.
 * Delegates to [ListingsRepository.createListing] under the hood,
 * keeping the create feature decoupled from the listings feature at the domain level.
 */
interface CreateListingRepository {
    /**
     * Saves the listing locally and enqueues a background upload.
     * Returns immediately — the UI does not wait for network confirmation.
     */
    suspend fun createListing(newListing: NewListing): EmptyResult<DataError>
}

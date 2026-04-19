package com.rogers.createlisting.data.repository

import com.rogers.core.domain.error.DataError
import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.domain.result.EmptyResult
import com.rogers.createlisting.domain.model.NewListing
import com.rogers.createlisting.domain.repository.CreateListingRepository
import com.rogers.listings.domain.model.Listing
import com.rogers.listings.domain.repository.ListingsRepository
import java.util.UUID
import javax.inject.Inject

/**
 * Bridges the create-listing feature into the shared [ListingsRepository].
 *
 * Responsibilities:
 *  1. Generate a stable local UUID for the new listing.
 *  2. Stamp [createdAt] / [updatedAt] with current time (used for last-write-wins).
 *  3. Map local image URIs → imageUrls list (in a real app, these would be uploaded
 *     as part of the sync worker; here they are stored as-is for demo purposes).
 *  4. Delegate persistence + sync-queueing to [ListingsRepository.createListing].
 */
class DefaultCreateListingRepository @Inject constructor(
    private val listingsRepository: ListingsRepository
) : CreateListingRepository {

    override suspend fun createListing(newListing: NewListing): EmptyResult<DataError> {
        val now = System.currentTimeMillis()
        val listing = Listing(
            id = UUID.randomUUID().toString(),
            title = newListing.title,
            description = newListing.description,
            price = newListing.price,
            category = newListing.category,
            sellerId = "local_user",          // replaced by auth token in a real app
            sellerName = "You",
            imageUrls = newListing.localImageUris,
            location = newListing.location,
            createdAt = now,
            updatedAt = now,
            isFavorite = false,
            syncStatus = SyncStatus.PENDING,
            isPendingUpload = true
        )
        return listingsRepository.createListing(listing)
    }
}

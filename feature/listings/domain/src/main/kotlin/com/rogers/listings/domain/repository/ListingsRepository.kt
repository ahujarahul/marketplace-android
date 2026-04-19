// Path: feature/listings/domain/src/main/kotlin/com/rogers/listings/domain/repository/ListingsRepository.kt
package com.rogers.listings.domain.repository

import com.rogers.core.domain.error.DataError
import com.rogers.core.domain.result.EmptyResult
import com.rogers.listings.domain.model.Listing
import kotlinx.coroutines.flow.Flow

/**
 * Contract for accessing and managing marketplace listings.
 *
 * Offline-first strategy:
 *   - [getListings] always emits from Room (the single source of truth).
 *   - [syncListings] fetches remote data and upserts into Room; the Flow auto-updates.
 *   - [createListing] writes to Room immediately; if offline, marks as [isPendingUpload]
 *     and queues a WorkManager job to upload when connectivity returns.
 */
interface ListingsRepository {

    /** Observe all listings from local DB, ordered by creation date descending. */
    fun getListings(): Flow<List<Listing>>

    /** Observe a single listing by its ID. */
    fun getListingById(id: String): Flow<Listing?>

    /**
     * Fetch fresh listings from the remote API and upsert into Room.
     * Returns an error if the network call fails; Room data is unaffected.
     */
    suspend fun syncListings(): EmptyResult<DataError>

    /**
     * Persist a new listing locally.
     * If offline, marks as pending and enqueues [SyncUploadWorker].
     */
    suspend fun createListing(listing: Listing): EmptyResult<DataError>

    /**
     * Upload all pending listings to the remote API.
     * Called automatically by WorkManager; also exposed for manual retry.
     */
    suspend fun uploadPendingListings(): EmptyResult<DataError>

    /** Toggle favourite state for a listing — local only, no sync needed. */
    suspend fun toggleFavorite(listingId: String): EmptyResult<DataError.Local>

    /** Observe all favourited listings. */
    fun getFavorites(): Flow<List<Listing>>
}

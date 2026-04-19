package com.rogers.listings.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.rogers.core.data.network.get
import com.rogers.core.data.network.post
import com.rogers.core.domain.error.DataError
import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.domain.result.EmptyResult
import com.rogers.core.domain.result.Result
import com.rogers.core.domain.work.WorkScheduler
import com.rogers.listings.data.local.dao.ListingDao
import com.rogers.listings.data.remote.dto.ListingDto
import com.rogers.listings.data.remote.dto.ListingsResponseDto
import com.rogers.listings.data.remote.dto.SyncResponseDto
import com.rogers.listings.data.sync.SyncUploadWorker
import com.rogers.listings.domain.model.Listing
import com.rogers.listings.domain.repository.ListingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Offline-first implementation of [ListingsRepository].
 *
 * Architecture:
 *   - Room is the single source of truth.
 *   - [getListings] / [getListingById] / [getFavorites] emit directly from Room Flows.
 *   - [syncListings] fetches remote, applies last-write-wins conflict resolution, upserts Room.
 *   - [createListing] writes to Room immediately, marks pending, enqueues [SyncUploadWorker].
 *   - [uploadPendingListings] pushes all pending rows to the API and marks them synced.
 *
 * Conflict resolution (last-write-wins):
 *   During sync, if remote [updatedAt] > local [updatedAt], remote wins.
 *   Local isFavorite is always preserved — it is a client-only field.
 */
class OfflineFirstListingsRepository @Inject constructor(
    private val dao: ListingDao,
    private val httpClient: HttpClient,
    private val workScheduler: WorkScheduler
) : ListingsRepository {

    private fun enqueueSyncWorker() = workScheduler.schedulePendingUpload()
    override fun getListings(): Flow<List<Listing>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun getListingById(id: String): Flow<Listing?> =
        dao.observeById(id).map { it?.toDomain() }

    override fun getFavorites(): Flow<List<Listing>> =
        dao.observeFavorites().map { entities -> entities.map { it.toDomain() } }

    override suspend fun syncListings(): EmptyResult<DataError> {
        return when (val result = httpClient.get<ListingsResponseDto>("/api/listings")) {
            is Result.Success -> {
                val remoteListings = result.data.listings
                applyLastWriteWins(remoteListings)
                Result.Success(Unit)
            }

            is Result.Error -> Result.Error(result.error)
        }
    }

    /**
     * Conflict resolution: for each remote listing, check if we have a newer local version.
     * If local [updatedAt] > remote [updatedAt], skip the remote update (local wins).
     * Always preserve the local [isFavorite] flag.
     */
    private suspend fun applyLastWriteWins(remoteListings: List<ListingDto>) {
        val localMap = dao.getPendingUploads().associateBy { it.id }

        val toUpsert = remoteListings.mapNotNull { remote ->
            val local = localMap[remote.id]
            when {
                // Local pending upload is newer — skip remote, don't overwrite
                local != null && local.updatedAt > remote.updatedAt -> null
                // Remote is newer or no local — upsert, preserve favourite
                else -> remote.toEntity(
                    isFavorite = local?.isFavorite ?: false,
                    syncStatus = SyncStatus.SYNCED
                )
            }
        }
        dao.upsertAll(toUpsert)
    }

    override suspend fun createListing(listing: Listing): EmptyResult<DataError> {
        return try {
            val entity = listing.copy(
                syncStatus = SyncStatus.PENDING,
                isPendingUpload = true
            ).toEntity()
            dao.upsert(entity)
            enqueueSyncWorker()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun uploadPendingListings(): EmptyResult<DataError> {
        val pending = dao.getPendingUploads()
        if (pending.isEmpty()) return Result.Success(Unit)

        var lastError: DataError? = null

        pending.forEach { entity ->
            val listing = entity.toDomain()
            when (val result = httpClient.post<ListingDto, SyncResponseDto>(
                route = "/api/sync/listings",
                body = listing.toDto()
            )) {
                is Result.Success -> dao.markSynced(entity.id)
                is Result.Error -> {
                    dao.markFailed(entity.id)
                    lastError = result.error
                }
            }
        }

        return if (lastError != null) Result.Error(lastError!!)
        else Result.Success(Unit)
    }

    override suspend fun toggleFavorite(listingId: String): EmptyResult<DataError.Local> {
        return try {
            dao.toggleFavorite(listingId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    /**
     * Enqueues a [SyncUploadWorker] constrained to run only when the network is available.
     * WorkManager deduplicates by tag — only one upload job runs at a time.
     */
//    private fun enqueueSyncWorker() {
//        val request = OneTimeWorkRequestBuilder<SyncUploadWorker>()
//            .setConstraints(
//                Constraints.Builder()
//                    .setRequiredNetworkType(NetworkType.CONNECTED)
//                    .build()
//            )
//            .addTag(SyncUploadWorker.WORK_TAG)
//            .build()
//
//        WorkManager.getInstance(context)
//            .enqueue(request)
//    }
}

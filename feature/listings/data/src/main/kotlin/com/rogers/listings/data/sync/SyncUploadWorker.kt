// Path: feature/listings/data/src/main/kotlin/com/rogers/listings/data/sync/SyncUploadWorker.kt
package com.rogers.listings.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rogers.listings.domain.repository.ListingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * WorkManager [CoroutineWorker] that uploads all pending offline listings
 * to the remote API once a network connection is available.
 *
 * Triggered by [OfflineFirstListingsRepository.enqueueSyncWorker] whenever
 * a listing is created while offline. WorkManager handles:
 *   - Constraint enforcement (CONNECTED network)
 *   - Automatic retry with exponential back-off on failure
 *   - Persistence across process death and reboots
 *
 * Uses [HiltWorker] + [AssistedInject] so Hilt can inject the repository
 * while WorkManager controls instantiation via [WorkerFactory].
 */
@HiltWorker
class SyncUploadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val listingsRepository: ListingsRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return when (listingsRepository.uploadPendingListings()) {
            is com.rogers.core.domain.result.Result.Success -> Result.success()
            is com.rogers.core.domain.result.Result.Error -> {
                // Retry up to MAX_ATTEMPTS; after that, mark as failure
                if (runAttemptCount < MAX_ATTEMPTS) Result.retry()
                else Result.failure()
            }
        }
    }

    companion object {
        const val WORK_TAG = "sync_upload_worker"
        private const val MAX_ATTEMPTS = 3
    }
}

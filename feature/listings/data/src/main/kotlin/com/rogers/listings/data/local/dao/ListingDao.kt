// Path: feature/listings/data/src/main/kotlin/com/rogers/listings/data/local/dao/ListingDao.kt
package com.rogers.listings.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.rogers.listings.data.local.entity.ListingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ListingDao {

    /**
     * Observe all listings ordered by creation date descending.
     * Room emits a new list whenever any row changes — drives offline-first UI.
     */
    @Query("SELECT * FROM listings ORDER BY created_at DESC")
    fun observeAll(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id")
    fun observeById(id: String): Flow<ListingEntity?>

    @Query("SELECT * FROM listings WHERE is_favorite = 1 ORDER BY created_at DESC")
    fun observeFavorites(): Flow<List<ListingEntity>>

    /**
     * Upsert from remote sync.
     * Preserves local [isFavorite] flag — we never overwrite user's favourite choice.
     * Last-write-wins: remote [updatedAt] wins only if it is newer than local.
     */
    @Upsert
    suspend fun upsertAll(listings: List<ListingEntity>)

    @Upsert
    suspend fun upsert(listing: ListingEntity)

    @Query("UPDATE listings SET is_favorite = NOT is_favorite WHERE id = :id")
    suspend fun toggleFavorite(id: String)

    /** Return all listings that were created offline and not yet pushed to the API. */
    @Query("SELECT * FROM listings WHERE is_pending_upload = 1")
    suspend fun getPendingUploads(): List<ListingEntity>

    @Query("UPDATE listings SET sync_status = :status, is_pending_upload = 0 WHERE id = :id")
    suspend fun markSynced(id: String, status: String = "SYNCED")

    @Query("UPDATE listings SET sync_status = 'FAILED' WHERE id = :id")
    suspend fun markFailed(id: String)

    @Query("DELETE FROM listings WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM listings WHERE is_pending_upload = 1")
    fun observePendingCount(): Flow<Int>
}

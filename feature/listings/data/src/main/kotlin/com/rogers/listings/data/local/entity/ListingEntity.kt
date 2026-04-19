package com.rogers.listings.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for marketplace listings.
 *
 * [syncStatus]: mirrors [SyncStatus] enum as a String for Room compatibility.
 * [isPendingUpload]: true when a listing was created offline and not yet pushed to the API.
 * [updatedAt]: epoch millis — used as last-write-wins timestamp during conflict resolution.
 */
@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey
    val id: String,

    val title: String,
    val description: String,
    val price: Double,
    val category: String,

    @ColumnInfo(name = "seller_id")
    val sellerId: String,

    @ColumnInfo(name = "seller_name")
    val sellerName: String,

    @ColumnInfo(name = "image_urls")
    val imageUrls: String,           // JSON array stored as String

    val location: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "sync_status")
    val syncStatus: String = "SYNCED",

    @ColumnInfo(name = "is_pending_upload")
    val isPendingUpload: Boolean = false
)

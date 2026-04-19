package com.rogers.listings.data.repository

import com.rogers.core.domain.model.ListingCategory
import com.rogers.core.domain.model.SyncStatus
import com.rogers.listings.data.local.entity.ListingEntity
import com.rogers.listings.data.remote.dto.ListingDto
import com.rogers.listings.domain.model.Listing
import kotlinx.serialization.json.Json

// DTO → Entity

fun ListingDto.toEntity(
    isFavorite: Boolean = false,
    syncStatus: SyncStatus = SyncStatus.SYNCED,
    isPendingUpload: Boolean = false
): ListingEntity = ListingEntity(
    id = id,
    title = title,
    description = description,
    price = price,
    category = category,
    sellerId = sellerId,
    sellerName = sellerName,
    imageUrls = Json.encodeToString(imageUrls),
    location = location,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isFavorite = isFavorite,
    syncStatus = syncStatus.name,
    isPendingUpload = isPendingUpload
)

// Entity → Domain

fun ListingEntity.toDomain(): Listing = Listing(
    id = id,
    title = title,
    description = description,
    price = price,
    category = runCatching {
        ListingCategory.valueOf(category.uppercase())
    }.getOrDefault(ListingCategory.OTHER),
    sellerId = sellerId,
    sellerName = sellerName,
    imageUrls = runCatching {
        Json.decodeFromString<List<String>>(imageUrls)
    }.getOrDefault(emptyList()),
    location = location,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isFavorite = isFavorite,
    syncStatus = runCatching {
        SyncStatus.valueOf(syncStatus)
    }.getOrDefault(SyncStatus.SYNCED),
    isPendingUpload = isPendingUpload
)

// Domain → Entity

fun Listing.toEntity(): ListingEntity = ListingEntity(
    id = id,
    title = title,
    description = description,
    price = price,
    category = category.name,
    sellerId = sellerId,
    sellerName = sellerName,
    imageUrls = Json.encodeToString(imageUrls),
    location = location,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isFavorite = isFavorite,
    syncStatus = syncStatus.name,
    isPendingUpload = isPendingUpload
)

// Domain → DTO (for upload)

fun Listing.toDto(): ListingDto = ListingDto(
    id = id,
    title = title,
    description = description,
    price = price,
    category = category.name,
    sellerId = sellerId,
    sellerName = sellerName,
    imageUrls = imageUrls,
    location = location,
    createdAt = createdAt,
    updatedAt = updatedAt
)

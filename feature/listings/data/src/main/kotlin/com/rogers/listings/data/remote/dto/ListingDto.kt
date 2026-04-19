// Path: feature/listings/data/src/main/kotlin/com/rogers/listings/data/remote/dto/ListingDto.kt
package com.rogers.listings.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for the listings API response.
 * Mirrors the shape of mock/listings.json exactly.
 * Never used directly in the domain or presentation layer — always mapped first.
 */
@Serializable
data class ListingDto(
    val id: String,
    val title: String,
    val description: String,
    val price: Double,
    val category: String,
    @SerialName("seller_id") val sellerId: String,
    @SerialName("seller_name") val sellerName: String,
    @SerialName("image_urls") val imageUrls: List<String> = emptyList(),
    val location: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class ListingsResponseDto(
    val listings: List<ListingDto>
)

@Serializable
data class SyncResponseDto(
    val success: Boolean,
    val message: String = ""
)

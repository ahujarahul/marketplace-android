package com.rogers.marketplace.navigation

import kotlinx.serialization.Serializable

@Serializable
data object ListingsRoute

@Serializable
data class ListingDetailRoute(val listingId: String)

@Serializable
data object CreateListingRoute

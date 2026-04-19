package com.rogers.marketplace.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rogers.createlisting.presentation.screen.CreateListingScreen
import com.rogers.listings.presentation.detail.ListingDetailScreen
import com.rogers.listings.presentation.listings.ListingsScreen

/**
 * Each feature contributes its screens via [composable] extensions.
 * Cross-feature navigation is expressed as lambda callbacks — features never
 * import route objects from each other.
 */
@Composable
fun MarketplaceNavHost(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = ListingsRoute
    ) {
        // Listings list
        composable<ListingsRoute> {
            ListingsScreen(
                onNavigateToDetail = { listingId ->
                    navController.navigate(ListingDetailRoute(listingId))
                },
                onNavigateToCreate = {
                    navController.navigate(CreateListingRoute)
                }
            )
        }

        // Listing detail
        composable<ListingDetailRoute> {
            ListingDetailScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Create listing
        composable<CreateListingRoute> {
            CreateListingScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

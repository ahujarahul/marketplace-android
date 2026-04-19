package com.rogers.listings.presentation.listings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.presentation.ObserveAsEvents
import com.rogers.designsystem.MarketplaceTheme
import com.rogers.listings.presentation.R
import kotlinx.coroutines.launch

@Composable
fun ListingsScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    viewModel: ListingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ListingsEvent.NavigateToDetail -> onNavigateToDetail(event.listingId)
            is ListingsEvent.NavigateToCreateListing -> onNavigateToCreate()
            is ListingsEvent.ShowSnackbar -> scope.launch {
                snackbarHostState.showSnackbar(event.message.asString(context))
            }
        }
    }

    ListingsScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingsScreenContent(
    state: ListingsState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onAction: (ListingsAction) -> Unit
) {
    Scaffold(
        topBar = {
            ListingsTopBar(
                syncStatus = state.syncStatus,
                pendingCount = state.pendingUploadCount,
                isSyncing = state.isSyncing,
                onRefresh = { onAction(ListingsAction.OnRefresh) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAction(ListingsAction.OnCreateListingClick) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.create_listing))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search bar
            SearchBar(
                query = state.searchQuery,
                onQueryChange = { onAction(ListingsAction.OnSearchQueryChange(it)) },
                onSearch = {},
                active = false,
                onActiveChange = {},
                placeholder = { Text(stringResource(R.string.search_listings)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {}

            // Category filter chips
            CategoryFilterRow(
                selectedCategory = state.selectedCategory,
                showFavoritesOnly = state.showFavoritesOnly,
                onCategorySelected = { onAction(ListingsAction.OnCategorySelected(it)) },
                onToggleFavorites = { onAction(ListingsAction.OnToggleFavoritesFilter) }
            )

            // Content
            when {
                state.isLoading && state.listings.isEmpty() -> LoadingContent()
                state.isEmpty -> EmptyContent(
                    onRetry = { onAction(ListingsAction.OnRetry) }
                )

                else -> Listings(
                    listings = state.listings,
                    onListingClick = { onAction(ListingsAction.OnListingClick(it)) },
                    onToggleFavorite = { onAction(ListingsAction.OnToggleFavorite(it)) }
                )
            }
        }
    }
}

// Empty/ Loading states
@Composable
private fun LoadingContent() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyContent(onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.no_listings_found), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ListingsScreenContentPreview() {
    MarketplaceTheme {
        ListingsScreenContent(
            state = ListingsState(
                listings = listOf(
                    ListingUi(
                        id = "1", title = "iPhone 15 Pro Max",
                        description = "Like new, 256GB, Space Black",
                        formattedPrice = "CA$1,299.00", category = "Electronics",
                        sellerName = "John D.", primaryImageUrl = "",
                        location = "Toronto, ON", formattedDate = "Apr 12, 2026",
                        isFavorite = true, isPendingUpload = false,
                        syncStatus = SyncStatus.SYNCED
                    ),
                    ListingUi(
                        id = "2", title = "IKEA KALLAX Shelf",
                        description = "White, 4x4, great condition",
                        formattedPrice = "CA$120.00", category = "Furniture",
                        sellerName = "Sara M.", primaryImageUrl = "",
                        location = "Mississauga, ON", formattedDate = "Apr 10, 2026",
                        isFavorite = false, isPendingUpload = true,
                        syncStatus = SyncStatus.PENDING
                    )
                )
            ),
            onAction = {}
        )
    }
}

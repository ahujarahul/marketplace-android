package com.rogers.listings.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rogers.core.presentation.ObserveAsEvents
import com.rogers.designsystem.MarketplaceTheme
import kotlinx.coroutines.launch

@Composable
fun ListingDetailScreen(
    onNavigateBack: () -> Unit,
    viewModel: ListingDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ListingDetailEvent.NavigateBack -> onNavigateBack()
            is ListingDetailEvent.ShowSnackbar -> scope.launch {
                snackbarHostState.showSnackbar(event.message.asString(context))
            }
        }
    }

    ListingDetailContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailContent(
    state: ListingDetailState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onAction: (ListingDetailAction) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.title,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(ListingDetailAction.OnBack) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onAction(ListingDetailAction.OnToggleFavorite) }) {
                        val alpha = if (state.isFavorite) 1f else 0.4f
                        Icon(
                            imageVector = if (state.isFavorite) Icons.Default.Bookmark
                            else Icons.Default.BookmarkBorder,
                            contentDescription = if (state.isFavorite) "Remove from favorites"
                            else "Save to favorites",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.graphicsLayer { this.alpha = alpha }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when {
            state.isLoading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
            ) {
                // Primary image
                if (state.imageUrls.isNotEmpty()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(state.imageUrls.first())
                            .crossfade(true)
                            .build(),
                        contentDescription = state.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }

                Column(modifier = Modifier.padding(16.dp)) {
                    // Price
                    Text(
                        text = state.formattedPrice,
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(Modifier.height(4.dp))

                    // Title
                    Text(state.title, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(4.dp))

                    // Category chip + pending badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryPill(state.category)
                        if (state.isPendingUpload) {
                            CategoryPill("⏳ Pending sync", isError = true)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))

                    // Description
                    Text("Description", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(state.description, style = MaterialTheme.typography.bodyLarge)

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(16.dp))

                    // Seller info
                    ListingInfoRow("Seller", state.sellerName)
                    ListingInfoRow("Location", state.location)
                    ListingInfoRow("Listed", state.formattedDate)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ListingDetailContentPreview() {
    MarketplaceTheme {
        ListingDetailContent(
            state = ListingDetailState(
                id = "1",
                title = "iPhone 15 Pro Max",
                description = "Like new, 256GB, Space Black. Comes with original box and accessories.",
                formattedPrice = "CA$1,299.00",
                category = "Electronics",
                sellerName = "John D.",
                imageUrls = emptyList(),
                location = "Toronto, ON",
                formattedDate = "Apr 12, 2026",
                isFavorite = true,
                isLoading = false
            ),
            onAction = {}
        )
    }
}

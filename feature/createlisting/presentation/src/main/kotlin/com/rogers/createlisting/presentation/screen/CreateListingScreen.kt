package com.rogers.createlisting.presentation.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rogers.core.presentation.ObserveAsEvents
import com.rogers.createlisting.presentation.R
import com.rogers.designsystem.MarketplaceTheme
import kotlinx.coroutines.launch

@Composable
fun CreateListingScreen(
    onNavigateBack: () -> Unit,
    viewModel: CreateListingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val messageListingSaved = stringResource(R.string.listing_saved)
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is CreateListingEvent.NavigateBack -> onNavigateBack()
            is CreateListingEvent.ListingCreatedSuccess -> {

                scope.launch {
                    snackbarHostState.showSnackbar(messageListingSaved)
                }
                onNavigateBack()
            }

            is CreateListingEvent.ShowSnackbar -> scope.launch {
                snackbarHostState.showSnackbar(event.message.asString(context))
            }
        }
    }

    CreateListingContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateListingContent(
    state: CreateListingState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onAction: (CreateListingAction) -> Unit
) {
    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.toString()?.let { onAction(CreateListingAction.OnImagePicked(it)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_listing)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(CreateListingAction.OnBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title
            OutlinedTextField(
                value = state.title,
                onValueChange = { onAction(CreateListingAction.OnTitleChange(it)) },
                label = { Text(stringResource(R.string.title)) },
                isError = state.titleError != null,
                supportingText = state.titleError?.let { { Text(it.asString(LocalContext.current)) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Description
            OutlinedTextField(
                value = state.description,
                onValueChange = { onAction(CreateListingAction.OnDescriptionChange(it)) },
                label = { Text(stringResource(R.string.description)) },
                isError = state.descriptionError != null,
                supportingText = state.descriptionError?.let { { Text(it.asString(LocalContext.current)) } },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            // Price
            OutlinedTextField(
                value = state.priceText,
                onValueChange = { onAction(CreateListingAction.OnPriceChange(it)) },
                label = { Text(stringResource(R.string.price)) },
                isError = state.priceError != null,
                supportingText = state.priceError?.let { { Text(it.asString(LocalContext.current)) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                prefix = { Text("$") }
            )

            // Location
            OutlinedTextField(
                value = state.location,
                onValueChange = { onAction(CreateListingAction.OnLocationChange(it)) },
                label = { Text(stringResource(R.string.location)) },
                isError = state.locationError != null,
                supportingText = state.locationError?.let { { Text(it.asString(LocalContext.current)) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Category dropdown
            CategoryDropdown(
                selected = state.category,
                onSelect = { onAction(CreateListingAction.OnCategoryChange(it)) }
            )

            // Image picker section
            Text(stringResource(R.string.photos), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.imageUris.forEach { uri ->
                    ImageThumbnail(
                        uri = uri,
                        onRemove = { onAction(CreateListingAction.OnImageRemoved(uri)) }
                    )
                }
                if (state.imageUris.size < 5) {
                    AddImageButton { imagePickerLauncher.launch("image/*") }
                }
            }

            Spacer(Modifier.height(8.dp))

            // General error
            state.generalError?.let {
                Text(
                    text = it.asString(LocalContext.current),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Submit
            Button(
                onClick = { onAction(CreateListingAction.OnSubmit) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSubmitting
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.post_listing))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CreateListingContentPreview() {
    MarketplaceTheme {
        CreateListingContent(
            state = CreateListingState(title = "My Listing", priceText = "99.99"),
            onAction = {}
        )
    }
}

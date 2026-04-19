package com.rogers.listings.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rogers.core.domain.result.Result
import com.rogers.core.presentation.UiText
import com.rogers.core.presentation.toUiText
import com.rogers.listings.domain.repository.ListingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ListingDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ListingsRepository
) : ViewModel() {

    // listingId is injected via SavedStateHandle from the nav route
    private val listingId: String = checkNotNull(savedStateHandle["listingId"])

    private val _state = MutableStateFlow(ListingDetailState())
    val state = _state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ListingDetailState()
    )

    private val _events = Channel<ListingDetailEvent>()
    val events = _events.receiveAsFlow()

    private val priceFormat = NumberFormat.getCurrencyInstance(Locale.CANADA)
    private val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    init {
        repository.getListingById(listingId)
            .onEach { listing ->
                if (listing == null) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = UiText.DynamicString("Listing not found.")
                        )
                    }
                    return@onEach
                }
                _state.update {
                    it.copy(
                        id = listing.id,
                        title = listing.title,
                        description = listing.description,
                        formattedPrice = priceFormat.format(listing.price),
                        category = listing.category.displayName,
                        sellerName = listing.sellerName,
                        imageUrls = listing.imageUrls,
                        location = listing.location,
                        formattedDate = dateFormat.format(Date(listing.createdAt)),
                        isFavorite = listing.isFavorite,
                        isPendingUpload = listing.isPendingUpload,
                        syncStatus = listing.syncStatus,
                        isLoading = false,
                        error = null
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: ListingDetailAction) {
        when (action) {
            is ListingDetailAction.OnBack -> viewModelScope.launch {
                _events.send(ListingDetailEvent.NavigateBack)
            }

            is ListingDetailAction.OnToggleFavorite -> toggleFavorite()
            is ListingDetailAction.OnErrorDismissed -> _state.update { it.copy(error = null) }
        }
    }

    private fun toggleFavorite() {
        viewModelScope.launch {
            when (val result = repository.toggleFavorite(listingId)) {
                is com.rogers.core.domain.result.Result.Success -> Unit
                is Result.Error -> _events.send(
                    ListingDetailEvent.ShowSnackbar(result.error.toUiText())
                )
            }
        }
    }
}
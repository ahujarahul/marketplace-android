package com.rogers.listings.presentation.listings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.domain.result.Result
import com.rogers.core.presentation.toUiText
import com.rogers.listings.domain.model.Listing
import com.rogers.listings.domain.repository.ListingsRepository
import com.rogers.listings.domain.usecase.GetListingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ListingsViewModel @Inject constructor(
    private val getListingsUseCase: GetListingsUseCase,
    private val repository: ListingsRepository
) : ViewModel() {

    // Raw listings from Room — never filtered
    private val _allListings = MutableStateFlow<List<Listing>>(emptyList())

    // Filter criteria — driven by user actions
    private val _filterState = MutableStateFlow(FilterState())

    private val _syncState = MutableStateFlow(SyncState())

    // Combine raw listings + filters reactively
    // Any change to either triggers a fresh filtered emission
    val state: StateFlow<ListingsState> = combine(
        _allListings,
        _filterState,
        _syncState
    ) { listings, filters, sync ->
        val filtered = applyFilters(listings, filters)
        ListingsState(
            listings = filtered.map { it.toUi() },
            isLoading = sync.isLoading,
            isSyncing = sync.isSyncing,
            syncStatus = sync.syncStatus,
            error = sync.error,
            searchQuery = filters.searchQuery,
            selectedCategory = filters.selectedCategory,
            showFavoritesOnly = filters.showFavoritesOnly,
            pendingUploadCount = sync.pendingUploadCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ListingsState()
    )

    private val _events = Channel<ListingsEvent>()
    val events = _events.receiveAsFlow()

    init {
        observeListings()
        syncListings()
    }

    fun onAction(action: ListingsAction) {
        when (action) {
            is ListingsAction.OnRefresh -> syncListings()
            is ListingsAction.OnRetry -> syncListings()
            is ListingsAction.OnListingClick -> navigateToDetail(action.listingId)
            is ListingsAction.OnToggleFavorite -> toggleFavorite(action.listingId)
            is ListingsAction.OnSearchQueryChange ->
                _filterState.update { it.copy(searchQuery = action.query) }

            is ListingsAction.OnCategorySelected ->
                _filterState.update { it.copy(selectedCategory = action.category) }

            is ListingsAction.OnToggleFavoritesFilter ->
                _filterState.update { it.copy(showFavoritesOnly = !it.showFavoritesOnly) }

            is ListingsAction.OnCreateListingClick -> navigateToCreate()
            is ListingsAction.OnErrorDismissed ->
                _syncState.update { it.copy(error = null) }
        }
    }

    private fun observeListings() {
        getListingsUseCase()
            .onEach { listings -> _allListings.value = listings }
            .launchIn(viewModelScope)
    }

    private fun syncListings() {
        viewModelScope.launch {
            _syncState.update { it.copy(isSyncing = true, syncStatus = SyncStatus.SYNCING) }
            when (val result = repository.syncListings()) {
                is Result.Success -> _syncState.update {
                    it.copy(isSyncing = false, syncStatus = SyncStatus.SYNCED, error = null)
                }

                is Result.Error -> _syncState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = SyncStatus.FAILED,
                        error = result.error.toUiText()
                    )
                }
            }
        }
    }

    private fun navigateToDetail(listingId: String) {
        viewModelScope.launch { _events.send(ListingsEvent.NavigateToDetail(listingId)) }
    }

    private fun navigateToCreate() {
        viewModelScope.launch { _events.send(ListingsEvent.NavigateToCreateListing) }
    }

    private fun toggleFavorite(listingId: String) {
        viewModelScope.launch {
            when (val result = repository.toggleFavorite(listingId)) {
                is Result.Success -> Unit
                is Result.Error -> _events.send(
                    ListingsEvent.ShowSnackbar(result.error.toUiText())
                )
            }
        }
    }

    private fun applyFilters(listings: List<Listing>, filters: FilterState): List<Listing> =
        listings
            .filter { if (filters.showFavoritesOnly) it.isFavorite else true }
            .filter { if (filters.selectedCategory != null) it.category == filters.selectedCategory else true }
            .filter {
                if (filters.searchQuery.isBlank()) true
                else it.title.contains(filters.searchQuery, ignoreCase = true) ||
                        it.description.contains(filters.searchQuery, ignoreCase = true) ||
                        it.location.contains(filters.searchQuery, ignoreCase = true)
            }
}

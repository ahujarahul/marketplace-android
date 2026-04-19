package com.rogers.createlisting.presentation.screen

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rogers.core.presentation.UiText
import com.rogers.core.presentation.toUiText
import com.rogers.createlisting.domain.model.CreateListingValidationError
import com.rogers.createlisting.domain.model.NewListing
import com.rogers.createlisting.domain.repository.CreateListingRepository
import com.rogers.createlisting.domain.usecase.ValidateNewListingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
// avoid name clash with androidx.work.ListenableWorker.Result (WorkManager)
import com.rogers.core.domain.result.Result as DomainResult

@HiltViewModel
class CreateListingViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: CreateListingRepository,
    private val validateUseCase: ValidateNewListingUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(
        // Restore title/description from SavedStateHandle on process death
        CreateListingState(
            title = savedStateHandle[KEY_TITLE] ?: "",
            description = savedStateHandle[KEY_DESCRIPTION] ?: "",
            priceText = savedStateHandle[KEY_PRICE] ?: "",
            location = savedStateHandle[KEY_LOCATION] ?: ""
        )
    )
    val state = _state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = _state.value
    )

    private val _events = Channel<CreateListingEvent>()
    val events = _events.receiveAsFlow()

    fun onAction(action: CreateListingAction) {
        when (action) {
            is CreateListingAction.OnBack -> viewModelScope.launch {
                _events.send(CreateListingEvent.NavigateBack)
            }

            is CreateListingAction.OnTitleChange -> {
                savedStateHandle[KEY_TITLE] = action.value
                _state.update { it.copy(title = action.value, titleError = null) }
            }

            is CreateListingAction.OnDescriptionChange -> {
                savedStateHandle[KEY_DESCRIPTION] = action.value
                _state.update { it.copy(description = action.value, descriptionError = null) }
            }

            is CreateListingAction.OnPriceChange -> {
                savedStateHandle[KEY_PRICE] = action.value
                _state.update { it.copy(priceText = action.value, priceError = null) }
            }

            is CreateListingAction.OnCategoryChange ->
                _state.update { it.copy(category = action.category) }

            is CreateListingAction.OnLocationChange -> {
                savedStateHandle[KEY_LOCATION] = action.value
                _state.update { it.copy(location = action.value, locationError = null) }
            }

            is CreateListingAction.OnImagePicked ->
                _state.update { it.copy(imageUris = it.imageUris + action.uri) }

            is CreateListingAction.OnImageRemoved ->
                _state.update { it.copy(imageUris = it.imageUris - action.uri) }

            is CreateListingAction.OnSubmit -> submitListing()
        }
    }

    private fun submitListing() {
        val s = _state.value
        val price = s.priceText.toDoubleOrNull() ?: -1.0

        val newListing = NewListing(
            title = s.title,
            description = s.description,
            price = price,
            category = s.category,
            location = s.location,
            localImageUris = s.imageUris
        )

        when (val validation = validateUseCase(newListing)) {
            is DomainResult.Error -> {
                _state.update {
                    it.copy(
                        titleError = if (validation.error == CreateListingValidationError.TITLE_BLANK ||
                            validation.error == CreateListingValidationError.TITLE_TOO_LONG
                        )
                            UiText.DynamicString(validation.error.toMessage()) else null,
                        descriptionError = if (validation.error == CreateListingValidationError.DESCRIPTION_BLANK)
                            UiText.DynamicString(validation.error.toMessage()) else null,
                        priceError = if (validation.error == CreateListingValidationError.PRICE_INVALID)
                            UiText.DynamicString(validation.error.toMessage()) else null,
                        locationError = if (validation.error == CreateListingValidationError.LOCATION_BLANK)
                            UiText.DynamicString(validation.error.toMessage()) else null,
                    )
                }
            }

            is DomainResult.Success -> persistListing(newListing)
        }
    }

    private fun persistListing(newListing: NewListing) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            when (val result = repository.createListing(newListing)) {
                is DomainResult.Success -> {
                    _state.update { it.copy(isSubmitting = false) }
                    _events.send(CreateListingEvent.ListingCreatedSuccess)
                }

                is DomainResult.Error -> {
                    _state.update {
                        it.copy(isSubmitting = false, generalError = result.error.toUiText())
                    }
                }
            }
        }
    }

    private fun CreateListingValidationError.toMessage() = when (this) {
        CreateListingValidationError.TITLE_BLANK -> "Title is required"
        CreateListingValidationError.TITLE_TOO_LONG -> "Title must be 100 characters or fewer"
        CreateListingValidationError.DESCRIPTION_BLANK -> "Description is required"
        CreateListingValidationError.PRICE_INVALID -> "Enter a valid price greater than 0"
        CreateListingValidationError.LOCATION_BLANK -> "Location is required"
    }
}

private val KEY_TITLE = "title"
private val KEY_DESCRIPTION = "description"
private val KEY_PRICE = "price"
private val KEY_LOCATION = "location"
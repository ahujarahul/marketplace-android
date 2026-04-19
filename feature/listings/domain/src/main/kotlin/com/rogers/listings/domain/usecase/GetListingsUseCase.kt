// Path: feature/listings/domain/src/main/kotlin/com/rogers/listings/domain/usecase/GetListingsUseCase.kt
package com.rogers.listings.domain.usecase

import com.rogers.listings.domain.model.Listing
import com.rogers.listings.domain.repository.ListingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Encapsulates the logic for observing all marketplace listings.
 * Presentation layer depends on this use case, not directly on the repository.
 */
class GetListingsUseCase @Inject constructor(
    private val repository: ListingsRepository
) {
    operator fun invoke(): Flow<List<Listing>> = repository.getListings()
}

// Path: feature/listings/domain/src/main/kotlin/com/rogers/listings/domain/usecase/GetFavoritesUseCase.kt
package com.rogers.listings.domain.usecase

import com.rogers.listings.domain.model.Listing
import com.rogers.listings.domain.repository.ListingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetFavoritesUseCase @Inject constructor(
    private val repository: ListingsRepository
) {
    operator fun invoke(): Flow<List<Listing>> = repository.getFavorites()
}

package com.rogers.createlisting.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.rogers.core.domain.model.ListingCategory
import com.rogers.core.domain.result.Result
import com.rogers.createlisting.domain.model.CreateListingValidationError
import com.rogers.createlisting.domain.model.NewListing
import com.rogers.createlisting.domain.usecase.ValidateNewListingUseCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Unit tests for [ValidateNewListingUseCase].
 *
 * Tests validate each rule independently and confirm that a fully valid
 * [NewListing] returns [Result.Success].
 */
class ValidateNewListingUseCaseTest {

    private lateinit var useCase: ValidateNewListingUseCase

    @BeforeEach
    fun setUp() {
        useCase = ValidateNewListingUseCase()
    }

    // Helpers

    private fun validListing(
        title: String = "iPhone 15 Pro",
        description: String = "Great condition",
        price: Double = 999.0,
        location: String = "Toronto, ON"
    ) = NewListing(
        title = title,
        description = description,
        price = price,
        category = ListingCategory.ELECTRONICS,
        location = location
    )

    // Success

    @Test
    fun `valid listing returns Success`() {
        val result = useCase(validListing())
        assertThat(result).isInstanceOf(Result.Success::class)
    }

    // Title rules

    @Test
    fun `blank title returns TITLE_BLANK error`() {
        val result = useCase(validListing(title = ""))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.TITLE_BLANK)
    }

    @Test
    fun `whitespace-only title returns TITLE_BLANK error`() {
        val result = useCase(validListing(title = "   "))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.TITLE_BLANK)
    }

    @Test
    fun `title exceeding 100 characters returns TITLE_TOO_LONG error`() {
        val longTitle = "A".repeat(101)
        val result = useCase(validListing(title = longTitle))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.TITLE_TOO_LONG)
    }

    @Test
    fun `title at exactly 100 characters returns Success`() {
        val maxTitle = "A".repeat(100)
        val result = useCase(validListing(title = maxTitle))
        assertThat(result).isInstanceOf(Result.Success::class)
    }

    // Description rules

    @Test
    fun `blank description returns DESCRIPTION_BLANK error`() {
        val result = useCase(validListing(description = ""))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.DESCRIPTION_BLANK)
    }

    // Price rules

    @Test
    fun `zero price returns PRICE_INVALID error`() {
        val result = useCase(validListing(price = 0.0))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.PRICE_INVALID)
    }

    @Test
    fun `negative price returns PRICE_INVALID error`() {
        val result = useCase(validListing(price = -10.0))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.PRICE_INVALID)
    }

    @Test
    fun `price of 0_01 returns Success`() {
        val result = useCase(validListing(price = 0.01))
        assertThat(result).isInstanceOf(Result.Success::class)
    }

    // Location rules

    @Test
    fun `blank location returns LOCATION_BLANK error`() {
        val result = useCase(validListing(location = ""))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.LOCATION_BLANK)
    }

    @Test
    fun `whitespace-only location returns LOCATION_BLANK error`() {
        val result = useCase(validListing(location = "  "))
        assertThat(result).isInstanceOf(Result.Error::class)
        assertThat((result as Result.Error).error)
            .isEqualTo(CreateListingValidationError.LOCATION_BLANK)
    }
}

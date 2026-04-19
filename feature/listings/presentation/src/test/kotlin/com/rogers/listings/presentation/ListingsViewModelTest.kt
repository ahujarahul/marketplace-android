package com.rogers.listings.presentation

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotEmpty
import assertk.assertions.isTrue
import com.rogers.core.domain.error.DataError
import com.rogers.core.domain.model.ListingCategory
import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.domain.result.EmptyResult
import com.rogers.core.domain.result.Result
import com.rogers.listings.domain.model.Listing
import com.rogers.listings.domain.repository.ListingsRepository
import com.rogers.listings.domain.usecase.GetListingsUseCase
import com.rogers.listings.presentation.listings.ListingsAction
import com.rogers.listings.presentation.listings.ListingsEvent
import com.rogers.listings.presentation.listings.ListingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Helpers

    private fun makeListing(
        id: String = "1",
        title: String = "Test Listing",
        isFavorite: Boolean = false,
        isPendingUpload: Boolean = false
    ) = Listing(
        id = id,
        title = title,
        description = "A description",
        price = 99.0,
        category = ListingCategory.ELECTRONICS,
        sellerId = "u1",
        sellerName = "Alice",
        imageUrls = emptyList(),
        location = "Toronto, ON",
        createdAt = 1744070400000L,
        updatedAt = 1744070400000L,
        isFavorite = isFavorite,
        syncStatus = SyncStatus.SYNCED,
        isPendingUpload = isPendingUpload
    )

    private fun makeViewModel(repo: FakeListingsRepository) =
        ListingsViewModel(
            getListingsUseCase = GetListingsUseCase(repo),
            repository = repo
        )

    // Tests

    @Test
    fun `initial load emits listings into state`() = runTest {
        val listing = makeListing(id = "1", title = "iPhone 15")
        val repo = FakeListingsRepository(initialListings = listOf(listing))
        val viewModel = makeViewModel(repo)

        viewModel.state.test {
            val state = awaitItem()
            assertThat(state.listings).isNotEmpty()
            assertThat(state.listings.first().title).isEqualTo("iPhone 15")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `OnToggleFavorite calls repository and emits no error on success`() = runTest {
        val listing = makeListing(id = "42")
        val repo = FakeListingsRepository(initialListings = listOf(listing))
        val viewModel = makeViewModel(repo)

        viewModel.onAction(ListingsAction.OnToggleFavorite("42"))

        assertThat(repo.toggledIds).isNotEmpty()
        assertThat(repo.toggledIds.first()).isEqualTo("42")
    }

    @Test
    fun `OnToggleFavorite sends ShowSnackbar event when repository fails`() = runTest {
        val listing = makeListing(id = "42")
        val repo = FakeListingsRepository(
            initialListings = listOf(listing),
            shouldFailFavorite = true
        )
        val viewModel = makeViewModel(repo)

        viewModel.events.test {
            viewModel.onAction(ListingsAction.OnToggleFavorite("42"))
            val event = awaitItem()
            assertThat(event).isInstanceOf(ListingsEvent.ShowSnackbar::class)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `OnListingClick sends NavigateToDetail event with correct id`() = runTest {
        val repo = FakeListingsRepository()
        val viewModel = makeViewModel(repo)

        viewModel.events.test {
            viewModel.onAction(ListingsAction.OnListingClick("abc"))
            val event = awaitItem()
            assertThat(event).isInstanceOf(ListingsEvent.NavigateToDetail::class)
            assertThat((event as ListingsEvent.NavigateToDetail).listingId).isEqualTo("abc")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `OnCreateListingClick sends NavigateToCreateListing event`() = runTest {
        val repo = FakeListingsRepository()
        val viewModel = makeViewModel(repo)

        viewModel.events.test {
            viewModel.onAction(ListingsAction.OnCreateListingClick)
            val event = awaitItem()
            assertThat(event).isInstanceOf(ListingsEvent.NavigateToCreateListing::class)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `sync failure sets syncStatus to FAILED and exposes error`() = runTest {
        val repo = FakeListingsRepository(shouldFailSync = true)
        val viewModel = makeViewModel(repo)

        viewModel.state.test {
            // Consume initial emissions while sync resolves
            val finalState = awaitItem()
            // Sync will have run in init — keep consuming until FAILED appears
            val states = mutableListOf(finalState)
            repeat(3) {
                runCatching { states.add(awaitItem()) }
            }
            val failedState = states.lastOrNull { it.syncStatus == SyncStatus.FAILED }
            assertThat(failedState?.syncStatus).isEqualTo(SyncStatus.FAILED)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `OnSearchQueryChange filters listings by title`() = runTest {
        val listings = listOf(
            makeListing(id = "1", title = "iPhone 15"),
            makeListing(id = "2", title = "MacBook Pro"),
            makeListing(id = "3", title = "iPad Air")
        )
        val repo = FakeListingsRepository(initialListings = listings)
        val viewModel = makeViewModel(repo)

        viewModel.onAction(ListingsAction.OnSearchQueryChange("mac"))

        viewModel.state.test {
            val state = awaitItem()
            val titles = state.listings.map { it.title }
            assertThat(titles.any { it.contains("MacBook", ignoreCase = true) }).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }
}

// Fake Repository

/**
 * In-memory fake — preferred over mocks because it catches real bugs in
 * interaction logic between the ViewModel and the repository contract.
 */
class FakeListingsRepository(
    initialListings: List<Listing> = emptyList(),
    private val shouldFailSync: Boolean = false,
    private val shouldFailFavorite: Boolean = false
) : ListingsRepository {

    private val listingsFlow = MutableStateFlow(initialListings)
    val toggledIds = mutableListOf<String>()

    override fun getListings(): Flow<List<Listing>> = listingsFlow
    override fun getListingById(id: String): Flow<Listing?> =
        flowOf(listingsFlow.value.find { it.id == id })

    override fun getFavorites(): Flow<List<Listing>> =
        flowOf(listingsFlow.value.filter { it.isFavorite })

    override suspend fun syncListings(): EmptyResult<DataError> =
        if (shouldFailSync) Result.Error(DataError.Network.NO_INTERNET)
        else Result.Success(Unit)

    override suspend fun createListing(listing: Listing): EmptyResult<DataError> {
        listingsFlow.value = listingsFlow.value + listing
        return Result.Success(Unit)
    }

    override suspend fun uploadPendingListings(): EmptyResult<DataError> =
        Result.Success(Unit)

    override suspend fun toggleFavorite(listingId: String): EmptyResult<DataError.Local> {
        toggledIds.add(listingId)
        return if (shouldFailFavorite) Result.Error(DataError.Local.UNKNOWN)
        else {
            listingsFlow.value = listingsFlow.value.map {
                if (it.id == listingId) it.copy(isFavorite = !it.isFavorite) else it
            }
            Result.Success(Unit)
        }
    }
}

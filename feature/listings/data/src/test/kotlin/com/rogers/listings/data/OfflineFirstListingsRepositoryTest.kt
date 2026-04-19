package com.rogers.listings.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotEmpty
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.rogers.core.domain.model.ListingCategory
import com.rogers.core.domain.model.SyncStatus
import com.rogers.core.domain.result.Result
import com.rogers.core.domain.work.WorkScheduler
import com.rogers.listings.data.local.dao.ListingDao
import com.rogers.listings.data.local.entity.ListingEntity
import com.rogers.listings.data.remote.dto.ListingDto
import com.rogers.listings.data.remote.dto.ListingsResponseDto
import com.rogers.listings.data.repository.OfflineFirstListingsRepository
import com.rogers.listings.domain.model.Listing
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstListingsRepositoryTest {

    // Helpers
    private fun makeEntity(
        id: String = "1",
        title: String = "Test",
        updatedAt: Long = 1000L,
        isFavorite: Boolean = false,
        isPendingUpload: Boolean = false,
        syncStatus: String = "SYNCED"
    ) = ListingEntity(
        id = id,
        title = title,
        description = "desc",
        price = 10.0,
        category = "ELECTRONICS",
        sellerId = "u1",
        sellerName = "Alice",
        imageUrls = "[]",
        location = "Toronto",
        createdAt = 1000L,
        updatedAt = updatedAt,
        isFavorite = isFavorite,
        syncStatus = syncStatus,
        isPendingUpload = isPendingUpload
    )

    private fun makeDomain(
        id: String = "1",
        isPendingUpload: Boolean = false,
        syncStatus: SyncStatus = SyncStatus.SYNCED
    ) = Listing(
        id = id,
        title = "Domain listing",
        description = "desc",
        price = 10.0,
        category = ListingCategory.ELECTRONICS,
        sellerId = "u1",
        sellerName = "Alice",
        imageUrls = emptyList(),
        location = "Toronto",
        createdAt = 1000L,
        updatedAt = System.currentTimeMillis(),
        isFavorite = false,
        syncStatus = syncStatus,
        isPendingUpload = isPendingUpload
    )

    private fun makeRemoteDto(
        id: String = "1",
        title: String = "Remote listing",
        updatedAt: Long = 2000L        // newer than local default of 1000
    ) = ListingDto(
        id = id,
        title = title,
        description = "remote desc",
        price = 99.0,
        category = "ELECTRONICS",
        sellerId = "u1",
        sellerName = "Alice",
        imageUrls = emptyList(),
        location = "Vancouver",
        createdAt = 500L,
        updatedAt = updatedAt
    )

    // Test 1: createListing marks entity as pending

    @Test
    fun `createListing persists listing as pending upload`() = runTest {
        val dao = FakeListingDao()
        val client = makeHttpClient(listOf())
        val repo = makeRepo(dao)

        val listing = makeDomain(id = "new-1")
        repo.createListing(listing)

        val upserted = dao.upsertedEntities.firstOrNull { it.id == "new-1" }
            ?: dao.singleUpserts.firstOrNull { it.id == "new-1" }

        assertThat(upserted).isNotNull()
        assertThat(upserted!!.isPendingUpload).isTrue()
        assertThat(upserted.syncStatus).isEqualTo(SyncStatus.PENDING.name)
    }

    // Test 2: last-write-wins — local pending newer than remote

    @Test
    fun `syncListings does NOT overwrite local pending when local is newer`() = runTest {
        // Local entity: updatedAt = 9000 (newer), pending upload
        val localEntity = makeEntity(
            id = "1",
            updatedAt = 9000L,
            isPendingUpload = true,
            syncStatus = "PENDING"
        )
        val dao = FakeListingDao(pendingEntities = listOf(localEntity))

        // Remote: updatedAt = 2000 (older)
        val remoteDto = makeRemoteDto(id = "1", updatedAt = 2000L)
        val client = makeHttpClient(listOf(remoteDto))
        val repo = makeRepo(dao = dao, client = client)

        repo.syncListings()

        // The entity with id "1" must NOT be in the upsertedEntities list
        // because local is newer — conflict resolution skipped it
        val overwritten = dao.upsertedEntities.find { it.id == "1" }
        assertThat(overwritten).isNull()
    }

    // Test 3: last-write-wins — remote newer wins

    @Test
    fun `syncListings upserts remote listing when remote is newer`() = runTest {
        // No local pending for this id — remote is freely upserted
        val dao = FakeListingDao(pendingEntities = emptyList())
        val remote = makeRemoteDto(id = "99", title = "Remote Wins", updatedAt = 5000L)
        val client = makeHttpClient(listOf(remote))
        val repo = makeRepo(dao = dao, client = client)

        val result = repo.syncListings()

        assertThat(result).isInstanceOf(Result.Success::class)
        val upserted = dao.upsertedEntities.find { it.id == "99" }
        assertThat(upserted).isNotNull()
        assertThat(upserted!!.title).isEqualTo("Remote Wins")
    }

    // Test 4: isFavorite preserved during remote sync

    @Test
    fun `syncListings preserves local isFavorite flag during upsert`() = runTest {
        // Local pending entity has isFavorite = true, updatedAt older than remote
        val localEntity = makeEntity(
            id = "fav-1",
            updatedAt = 100L,
            isFavorite = true,
            isPendingUpload = true
        )
        val dao = FakeListingDao(pendingEntities = listOf(localEntity))
        val remote = makeRemoteDto(id = "fav-1", updatedAt = 9999L) // remote is newer
        val client = makeHttpClient(listOf(remote))
        val repo = makeRepo(dao = dao, client = client)

        repo.syncListings()

        val upserted = dao.upsertedEntities.find { it.id == "fav-1" }
        assertThat(upserted).isNotNull()
        // isFavorite must be preserved from local, NOT overwritten by remote
        assertThat(upserted!!.isFavorite).isTrue()
    }

    // Test 5: toggleFavorite calls dao

    @Test
    fun `toggleFavorite returns Success and records toggle call`() = runTest {
        val dao = FakeListingDao()
        val client = makeHttpClient(emptyList())
        val repo = makeRepo(dao)

        val result = repo.toggleFavorite("listing-42")

        assertThat(result).isInstanceOf(Result.Success::class)
        assertThat(dao.toggledIds).isNotEmpty()
        assertThat(dao.toggledIds.first()).isEqualTo("listing-42")
    }

    // Test 6: syncListings returns Error on network failure

    @Test
    fun `syncListings returns Network error when API call fails`() = runTest {
        val dao = FakeListingDao()
        val client = makeFailingHttpClient()
        val repo = makeRepo(dao, client)

        val result = repo.syncListings()

        assertThat(result).isInstanceOf(Result.Error::class)
    }

    // Factory helpers

    private fun makeHttpClient(listings: List<ListingDto>): HttpClient {
        val responseJson = Json.encodeToString(ListingsResponseDto(listings))
        val engine = MockEngine {
            respond(
                content = responseJson,
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType,
                    ContentType.Application.Json.toString()
                )
            )
        }
        return HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    }

    private fun makeFailingHttpClient(): HttpClient {
        val engine = MockEngine {
            respond(content = "", status = HttpStatusCode.InternalServerError)
        }
        return HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    }

    /**
     * We use a FakeContext here because the real [OfflineFirstListingsRepository]
     * needs a Context only for enqueuing WorkManager. We supply a test double that
     * no-ops the work enqueue call so we don't need Robolectric.
     */
    private fun makeRepo(
        dao: FakeListingDao = FakeListingDao(),
        client: HttpClient = makeHttpClient(listOf())
    ) = OfflineFirstListingsRepository(
        dao = dao,
        httpClient = client,
        workScheduler = FakeWorkScheduler()
    )
}

class FakeWorkScheduler: WorkScheduler {
    var scheduleCallCount = 0
    override fun schedulePendingUpload() { scheduleCallCount++ }
}

// Fake DAO

class FakeListingDao(
    private val pendingEntities: List<ListingEntity> = emptyList()
) : ListingDao {

    val upsertedEntities = mutableListOf<ListingEntity>()
    val singleUpserts = mutableListOf<ListingEntity>()
    val toggledIds = mutableListOf<String>()
    val markedSynced = mutableListOf<String>()
    val markedFailed = mutableListOf<String>()

    private val store = MutableStateFlow(pendingEntities)

    override fun observeAll(): Flow<List<ListingEntity>> = store
    override fun observeById(id: String): Flow<ListingEntity?> =
        store.map { it.find { e -> e.id == id } }

    override fun observeFavorites(): Flow<List<ListingEntity>> =
        store.map { it.filter { e -> e.isFavorite } }

    override suspend fun upsertAll(listings: List<ListingEntity>) {
        upsertedEntities.addAll(listings)
    }

    override suspend fun upsert(listing: ListingEntity) {
        singleUpserts.add(listing)
        store.value = store.value + listing
    }

    override suspend fun toggleFavorite(id: String) {
        toggledIds.add(id)
    }

    override suspend fun getPendingUploads(): List<ListingEntity> = pendingEntities
    override suspend fun markSynced(id: String, status: String) {
        markedSynced.add(id)
    }

    override suspend fun markFailed(id: String) {
        markedFailed.add(id)
    }

    override suspend fun deleteById(id: String) { /* no-op */
    }

    override fun observePendingCount(): Flow<Int> = flowOf(pendingEntities.size)
}


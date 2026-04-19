# Engineering Standards — Rogers Marketplace

## 1. Architecture

| Concern              | Decision                                       | Rationale                                                                                                                            |
|----------------------|------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------|
| Overall pattern      | Clean Architecture + MVI                       | Clear separation of concerns; ViewModel is the single owner of UI state; easy to test each layer in isolation                        |
| Module strategy      | Feature-layered modularization                 | Build times scale with feature count; features can't accidentally couple to each other; parallel builds per module                   |
| Presentation pattern | MVI (State / Action / Event)                   | Unidirectional data flow prevents state inconsistency; Events ensure one-time side effects (navigation, snackbars) fire exactly once |
| DI framework         | Hilt                                           | Compile-time safety, no runtime crashes from missing bindings; official Jetpack recommendation; deep WorkManager integration         |
| Navigation           | Compose Navigation with `@Serializable` routes | Type-safe argument passing; no stringly-typed route strings; routes are data classes/objects                                         |

---

## 2. Offline-First Strategy

- **Room is the single source of truth.** The UI never observes network responses directly.
- All `getX()` methods return `Flow<T>` from Room; the network is a write-path only.
- On launch: Room emits cached data immediately → UI is usable with zero network latency.
- `syncListings()` runs in the background; success silently updates Room; failure shows a badge but
  does not wipe the cached list.
- New listings created while offline are persisted to Room immediately with `syncStatus = PENDING`.
- `WorkManager` (constrained to `CONNECTED`) picks up pending rows and uploads them; retries up to 3
  times with exponential back-off.

---

## 3. Conflict Resolution

**Strategy: Last-Write-Wins on `updatedAt` timestamp.**

During `syncListings()`:

1. Fetch all pending local rows (those with `isPendingUpload = true`).
2. For each remote listing, check if a local pending version exists:
    - If `local.updatedAt > remote.updatedAt` → local wins, skip the remote update.
    - Otherwise → upsert remote data.
3. The `isFavorite` flag is **always** taken from local state — it is a client-only field, never
   synced.

**Trade-off:** Last-write-wins is simple and sufficient for a single-user marketplace. A multi-user
collaborative edit scenario would require a more sophisticated CRDT or server-side merge strategy.

---

## 4. Error Handling

- All functions that can fail return `Result<T, E : Error>` — no raw exceptions in public APIs.
- `DataError.Network` covers all HTTP/connectivity failures.
- `DataError.Local` covers Room/disk failures.
- Feature-specific errors (e.g., `CreateListingValidationError`) implement `Error` directly.
- Errors are mapped to `UiText` only at the presentation boundary — domain and data layers never
  reference Android resources.
- `CancellationException` is always re-thrown — coroutine cancellation is never swallowed.

---

## 5. Testing Strategy

| Layer                    | Approach                                                | Tools                                              |
|--------------------------|---------------------------------------------------------|----------------------------------------------------|
| Domain (use cases)       | Pure unit tests, no mocks                               | JUnit5, AssertK                                    |
| Data (repository)        | Unit tests with Fake DAO + Ktor MockEngine              | JUnit5, AssertK, Ktor MockEngine                   |
| Presentation (ViewModel) | Unit tests with Fake Repository + Turbine for Flows     | JUnit5, Turbine, AssertK, UnconfinedTestDispatcher |
| UI                       | Compose UI tests with Robot Pattern (for complex flows) | ComposeTestRule                                    |

**Fakes over mocks:** Fakes (in-memory implementations of domain interfaces) are preferred over
mocking frameworks. They catch real contract bugs and are easier to read and maintain.

**Dispatchers:** `Dispatchers.setMain(UnconfinedTestDispatcher())` in `@BeforeEach` — no injected
dispatchers in ViewModels unless they explicitly dispatch to IO.

**WorkScheduler** interface injected into OfflineFirstListingsRepository; 
**FakeWorkScheduler** used in tests — no subclassing, no Robolectric needed

---

## 6. Performance

| Concern                     | Approach                                                                                                  |
|-----------------------------|-----------------------------------------------------------------------------------------------------------|
| List rendering (200+ items) | `LazyColumn` with `key = { it.id }` — stable keys skip recomposition for unchanged items                  |
| State stability             | `@Stable` on state classes with `List<T>` fields — prevents full recomposition on unrelated state changes |
| Animation                   | `graphicsLayer { alpha = ... }` for icon animations — runs on the RenderThread, no recomposition          |
| Image memory                | Coil's `LruCache` (default 25% of available memory); thumbnails loaded at `88.dp` size to avoid overdraw  |
| DB queries                  | Room `Flow` with `observeAll()` — single query, reactive; no polling                                      |

---

## 7. Security

| Concern              | Approach                                                                                       |
|----------------------|------------------------------------------------------------------------------------------------|
| Token storage        | `EncryptedSharedPreferences` / DataStore with `MasterKey` (placeholder — no auth in this demo) |
| Input validation     | `ValidateNewListingUseCase` in the domain layer — validated before any persistence             |
| Network              | All traffic over HTTPS (MockEngine in demo; OkHttp with certificate pinning in production)     |
| Image URIs           | Local `content://` URIs never leave the device; only remote URLs are synced                    |
| No hardcoded secrets | `BuildConfig` fields populated from `local.properties` (not committed to VCS)                  |

---

## 8. Code Style

- **Kotlin idioms:** `data class`, `sealed interface`, `when` expressions, extension functions.
- **Naming:** Implementations named for what makes them unique (`OfflineFirstListingsRepository`,
  `RoomNoteDataSource`) — never suffixed with `Impl`.
- **No business logic in composables.** Every composable is a pure function of its `State`
  parameter.
- **Single responsibility:** One ViewModel per screen, one use case per operation, one data source
  per data origin.
- **Comments on non-obvious decisions** — especially trade-offs, conflict resolution logic, and
  WorkManager constraints. Code that reads obviously needs no comment.
- **No hardcoded strings** in composables — all user-visible strings go through `UiText` or
  `stringResource()`.

---

## 9. Dependency Management

- All versions managed in `gradle/libs.versions.toml` (version catalog).
- No hardcoded versions in `build.gradle.kts` files.
- `api()` used only when a dependency is part of a module's public API (e.g., `core:domain` exposes
  `Result` via `api()`); otherwise `implementation()`.

---

## 10. Trade-offs & Known Limitations

| Item                              | Decision                                                                 | Production alternative                                                                      |
|-----------------------------------|--------------------------------------------------------------------------|---------------------------------------------------------------------------------------------|
| No real API                       | Ktor MockEngine serves local JSON                                        | Swap to OkHttp engine + real BASE_URL                                                       |
| Single Room DB in `listings:data` | Simple for demo scope                                                    | Move to `:core:database` if multiple features share entities                                |
| `fallbackToDestructiveMigration`  | Safe for demo                                                            | Use `AutoMigration` or manual `Migration` objects in production                             |
| No auth / user accounts           | Out of scope                                                             | Add `:feature:auth` with JWT + EncryptedDataStore token storage                             |
| Image upload                      | Local URI stored as-is; not truly uploaded                               | Real implementation: compress → upload to S3/GCS in `SyncUploadWorker` → store returned URL |
| WorkScheduler interface           | Avoids Robolectric dependency; no subclassing; clean interface boundary  |                                                                                             |

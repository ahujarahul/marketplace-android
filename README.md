# Rogers Marketplace — Android Technical Assignment

An offline-first marketplace app where users can browse listings, mark favourites,
and create new listings while offline. The app syncs automatically when connectivity returns.

---

## Quick Start

### Prerequisites

| Tool           | Version                        |
|----------------|--------------------------------|
| Android Studio | Hedgehog (2023.1.1) or newer   |
| JDK            | 17                             |
| Android SDK    | API 35 (compile), API 26 (min) |
| Gradle         | 8.4 (wrapper included)         |

### Run the app

# Build & install on a connected device or emulator
./gradlew :app:installDebug

No API keys or environment variables are needed. All data is served from
bundled JSON assets (`app/src/main/assets/mock/`).

### Run unit tests

```bash
# All unit tests
./gradlew test

# Specific module
./gradlew :feature:createlisting:domain:test
./gradlew :feature:listings:presentation:test
./gradlew :feature:listings:data:test
```

---

## Project Structure

```
rogers-marketplace/
├── app/                              ← Application class, MainActivity, NavHost
├── core/
│   ├── domain/                       ← Result<T,E>, DataError, SyncStatus
│   ├── data/                         ← HttpClientFactory (MockEngine), SafeCall helpers
│   ├── presentation/                 ← UiText, ObserveAsEvents, DataError.toUiText()
│   └── design-system/                ← MarketplaceTheme, Color, Type
├── feature/
│   ├── listings/
│   │   ├── domain/                   ← Listing model, ListingsRepository interface, UseCases
│   │   ├── data/                     ← Room entities/DAOs, DTOs, mappers, OfflineFirstListingsRepository
│   │   └── presentation/             ← MVI State/Action/Event, ListingsViewModel, Screens
│   └── createlisting/
│       ├── domain/                   ← NewListing model, validation errors, CreateListingRepository interface
│       ├── data/                     ← DefaultCreateListingRepository
│       └── presentation/             ← CreateListingViewModel, CreateListingScreen
└── gradle/
    └── libs.versions.toml            ← Version catalog (single source of truth for deps)
```

---

## Architecture

**Clean Architecture + MVI** with feature-layered modularization.

```
Presentation  →  Domain  ←  Data
```

- **Domain** is pure Kotlin — no Android imports, no framework dependencies.
- **Data** implements domain interfaces; depends on domain only.
- **Presentation** depends on domain only; never imports from data.
- Features never depend on each other; cross-feature shared types live in `:core`.

See `ARCHITECTURE.md` for full diagrams.

---

## Key Technical Decisions

### Offline-First with Room as Single Source of Truth

All UI observes Room `Flow`s directly. Network responses are written to Room;
the UI automatically reacts. If the network call fails, stale local data is shown
without any error to the list — the error is surfaced only in the sync status badge.

### Conflict Resolution (Last-Write-Wins)

When syncing, if a local listing has `isPendingUpload = true` and its `updatedAt`
timestamp is **newer** than the remote version, the local version wins and the remote
update is skipped. The local `isFavorite` flag is **always** preserved — it is a
client-only field never sent to or overwritten by the server.

### Background Sync with WorkManager

`SyncUploadWorker` is a `CoroutineWorker` constrained to `CONNECTED` network type.
It is enqueued automatically when a listing is created offline. WorkManager handles
retry with exponential back-off (up to 3 attempts).

### MockEngine for API simulation

Since no real API endpoints exist, Ktor's `MockEngine` serves responses from
`assets/mock/listings.json`. Swapping to a real server requires only changing
`HttpClientFactory.create()` to use `OkHttpEngine` and pointing `BASE_URL`.

### Dependency Injection with Hilt

- `@Singleton` for DB, HttpClient, Repositories
- `@HiltViewModel` for all ViewModels
- `@HiltWorker` + `@AssistedInject` for `SyncUploadWorker`
- `@Binds` to bind interface → implementation (compile-time safe)

### Image Caching

Coil handles disk + memory image caching automatically. `AsyncImage` with `crossfade`
provides smooth loading. Images are loaded from `picsum.photos` seed URLs in mock data
so they load consistently without a real image server.

---

## Performance Considerations (200+ listings)

- `LazyColumn` with `key = { it.id }` — stable keys prevent full list recomposition on updates
- `@Stable` annotation on `ListingsState` — only fields that changed trigger recomposition
- `graphicsLayer { alpha = ... }` for favourite icon animation — animates below recomposition layer
- Coil's `LruCache` limits memory footprint for thumbnails
- Room `Flow` emissions are coalesced — rapid DB writes don't flood the UI

---

## Mock Data

All API responses are served from local JSON files:

| File                             | Description                          |
|----------------------------------|--------------------------------------|
| `assets/mock/listings.json`      | 20 realistic marketplace listings    |
| `assets/mock/sync_response.json` | Response for POST /api/sync/listings |

---

## Deliverables Checklist

- [x] Source code (this repo)
- [x] README with run steps
- [x] Architecture Diagram (`ARCHITECTURE.md`)
- [x] Sequence Diagram (`ARCHITECTURE.md`)
- [x] Engineering Standards (`ENGINEERING_STANDARDS.md`)
- [x] 3 unit tests (`ValidateNewListingUseCaseTest`, `ListingsViewModelTest`,
  `OfflineFirstListingsRepositoryTest`)
- [ ] 3-minute demo video ← record after running on device

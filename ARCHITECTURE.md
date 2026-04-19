# Architecture — Rogers Marketplace

## 1. Module Dependency Graph

```
                        ┌──────────────────────────────┐
                        │            :app              │
                        │  MarketplaceApp, MainActivity│
                        │  NavGraph (wires all modules)│
                        └──────────────┬───────────────┘
                                       │ depends on all
          ┌──────────────┬─────────────┼─────────────┬──────────────┐
          ▼              ▼             ▼             ▼              ▼
  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐ ┌──────────────┐
  │  :feature:   │ │  :feature:   │ │  :feature:   │ │  :feature:   │
  │  listings:   │ │  listings:   │ │ createlisting│ │ createlisting│
  │ presentation │ │    data      │ │ presentation │ │    data      │
  └──────┬───────┘ └──────┬───────┘ └──────┬───────┘ └──────┬───────┘
         │                │                │                │
         ▼                ▼                ▼                ▼
  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐ ┌──────────────┐
  │  :feature:   │ │  :feature:   │ │  :feature:   │ │  :feature:   │
  │  listings:   │ │  listings:   │ │ createlisting│ │ createlisting│
  │    domain    │ │    domain    │ │    domain    │ │    domain    │
  └──────┬───────┘ └──────┬───────┘ └──────┬───────┘ └──────┬───────┘
         │                │                │                │
         └────────────────┴────────────────┴────────────────┘
                                       │
                                       ▼
                        ┌──────────────────────────────┐
                        │         :core:domain         │
                        │  Result<T,E>, DataError,     │
                        │  SyncStatus, Error interface │
                        └──────────────────────────────┘
                                       ▲
                        ┌──────────────┴─────────────────┐
              ┌─────────┴──────────┐        ┌────────────┴─────────────┐
              │   :core:data       │        │  :core:presentation      │
              │  HttpClientFactory │        │  UiText, ObserveAsEvents │
              │  SafeCall helpers  │        │  DataError.toUiText()    │
              └────────────────────┘        └──────────────────────────┘
                                                      ▲
                                       ┌──────────────┘
                                       │
                        ┌──────────────┴──────────────┐
                        │      :core:design-system    │
                        │  MarketplaceTheme, Colors,  │
                        │  Typography                 │
                        └─────────────────────────────┘

Dependency rules:
  presentation → domain (own feature), core:domain, core:presentation, core:design-system
  data         → domain (own feature), core:domain, core:data
  domain       → core:domain only
  :app         → everything (wiring layer)
  Features NEVER depend on each other
```

---

## 2. Clean Architecture Layers (per feature)

```
  ┌─────────────────────────────────────────────────────────────────┐
  │                        PRESENTATION                             │
  │                                                                 │
  │   ListingsRoot ──► ListingsScreen        (Compose, dumb UI)     │
  │          │                                                      │
  │   ListingsViewModel  ◄──  GetListingsUseCase                    │
  │          │                      │                               │
  │   State / Action / Event        │                               │
  └──────────┼──────────────────────┼───────────────────────────────┘
             │                      │
             ▼                      ▼
  ┌─────────────────────────────────────────────────────────────────┐
  │                          DOMAIN                                 │
  │                                                                 │
  │   Listing (model)           ListingsRepository (interface)      │
  │   NewListing (model)        CreateListingRepository (interface) │
  │   ValidateNewListingUseCase GetListingsUseCase                  │
  │   SyncStatus                DataError, Result<T,E>              │
  └──────────────────────────────┬──────────────────────────────────┘
                                 │  implemented by
                                 ▼
  ┌─────────────────────────────────────────────────────────────────┐
  │                           DATA                                  │
  │                                                                 │
  │   OfflineFirstListingsRepository  ◄── Room DAO                  │
  │          │                              │                       │
  │          └──────────────────────────────┤                       │
  │                                         ▼                       │
  │   KtorHttpClient (MockEngine)     MarketplaceDatabase           │
  │          │                         ListingEntity                │
  │          ▼                         ListingDao                   │
  │   listings.json (assets)                                        │
  │                                                                 │
  │   SyncUploadWorker (WorkManager)                                │
  └─────────────────────────────────────────────────────────────────┘
```

---

## 3. Offline-First Data Flow

```
  App Launch
      │
      ├─► Room Flow emits cached listings ──► UI renders immediately
      │
      └─► syncListings() called in ViewModel.init
                │
                ├─[Online]──► GET /api/listings (MockEngine → listings.json)
                │                    │
                │             last-write-wins conflict resolution
                │                    │
                │             upsertAll() to Room
                │                    │
                │             Room Flow emits updated list ──► UI auto-updates
                │
                └─[Offline]── Result.Error(NO_INTERNET)
                                    │
                              syncStatus = FAILED
                                    │
                              UI shows sync badge, cached data still visible
```

---

## 4. Create Listing Sequence Diagram

```
  User                 CreateListingScreen    CreateListingViewModel   CreateListingRepository
    │                          │                        │                        │
    │── fills form ──────────► │                        │                        │
    │── taps "Post Listing" ──►│                        │                        │
    │                          │── OnSubmit ───────────►│                        │
    │                          │                        │── validateUseCase() ──►│
    │                          │                        │◄── Result.Success ─────│
    │                          │                        │                        │
    │                          │                        │── createListing() ────►│
    │                          │                        │                        │── upsert to Room
    │                          │                        │                        │   (syncStatus=PENDING)
    │                          │                        │                        │── enqueue WorkManager
    │                          │                        │◄── Result.Success ─────│
    │                          │                        │                        │
    │                          │◄── ListingCreatedSuccess event ─────────────────│
    │                          │── popBackStack() ──────►│                       │
    │◄── navigated back ───────│                        │                        │
    │                          │                        │                        │
    │                    [connectivity returns]          │                        │
    │                          │                        │         WorkManager fires SyncUploadWorker
    │                          │                        │                        │── POST /api/sync/listings
    │                          │                        │                        │── markSynced() in Room
    │                          │                        │                        │
    │                    Room Flow emits ───────────────►│                       │
    │◄── listing shown as SYNCED ──────────────────────►│                       │
```

---

## 5. Sync Conflict Resolution Logic

```
  For each listing returned by remote sync:

  ┌──────────────────────────────────────────────────────┐
  │  Is there a local pending upload for this listing ID? │
  └──────────────────────────┬───────────────────────────┘
                             │
              ┌──── YES ─────┴───── NO ──────────────────┐
              │                                           │
              ▼                                           ▼
  ┌─────────────────────────────┐          ┌─────────────────────────┐
  │ local.updatedAt >           │          │  Upsert remote into Room │
  │ remote.updatedAt?           │          │  (preserve isFavorite    │
  └──────┬──────────────────────┘          │   from local if exists)  │
         │                                 └─────────────────────────┘
    YES  │   NO
         │    │
         ▼    ▼
  ┌──────┐  ┌─────────────────────────────────────────────┐
  │ SKIP │  │ Upsert remote (local.updatedAt ≤ remote)     │
  │      │  │ Preserve local isFavorite flag               │
  └──────┘  └─────────────────────────────────────────────┘

  isFavorite is ALWAYS taken from local state — it is a client-only field
  and is never sent to or overwritten by the remote API.
```

---

## 6. WorkManager Background Upload Flow

```
  createListing() called (offline or online)
          │
          ├─► Room upsert (syncStatus = PENDING, isPendingUpload = true)
          │
          └─► WorkManager.enqueue(SyncUploadWorker)
                    │  Constraint: NetworkType.CONNECTED
                    │
               [network available]
                    │
                    ▼
              SyncUploadWorker.doWork()
                    │
                    ├─► dao.getPendingUploads()
                    │
                    ├─► For each pending:
                    │       POST /api/sync/listings
                    │       ├─[200]─► dao.markSynced(id)
                    │       └─[err]─► dao.markFailed(id) + retry (max 3)
                    │
                    └─► Result.success() or Result.retry() or Result.failure()
```

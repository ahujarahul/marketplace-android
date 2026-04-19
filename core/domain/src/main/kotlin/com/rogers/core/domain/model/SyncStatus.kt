// Path: core/domain/src/main/kotlin/com/rogers/core/domain/model/SyncStatus.kt
package com.rogers.core.domain.model

/**
 * Represents the current sync state between local DB and remote API.
 * Surfaced in the UI to give users feedback on connectivity and pending operations.
 */
enum class SyncStatus {
    /** All local changes have been pushed to the server. */
    SYNCED,

    /** There are pending creates/edits queued locally, waiting for connectivity. */
    PENDING,

    /** A sync operation is currently in progress. */
    SYNCING,

    /** The last sync attempt failed. */
    FAILED
}

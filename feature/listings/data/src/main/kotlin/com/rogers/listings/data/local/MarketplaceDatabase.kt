// Path: feature/listings/data/src/main/kotlin/com/rogers/listings/data/local/MarketplaceDatabase.kt
package com.rogers.listings.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.rogers.listings.data.local.dao.ListingDao
import com.rogers.listings.data.local.entity.ListingEntity

/**
 * Single Room database for the marketplace app.
 *
 * Version history:
 *   1 → initial schema
 *
 * Trade-off: In a larger app this would live in :core:database so multiple
 * feature modules can share entities and DAOs without circular dependencies.
 * For this assignment, a single feature-level DB keeps the module graph simple.
 */
@Database(
    entities = [ListingEntity::class],
    version = 1,
    exportSchema = true
)
abstract class MarketplaceDatabase : RoomDatabase() {
    abstract fun listingDao(): ListingDao

    companion object {
        const val DATABASE_NAME = "marketplace.db"
    }
}

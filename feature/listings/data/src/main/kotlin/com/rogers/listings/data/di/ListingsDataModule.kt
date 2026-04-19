package com.rogers.listings.data.di

import android.content.Context
import androidx.room.Room
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.rogers.core.domain.work.WorkScheduler
import com.rogers.listings.data.local.MarketplaceDatabase
import com.rogers.listings.data.local.dao.ListingDao
import com.rogers.listings.data.repository.OfflineFirstListingsRepository
import com.rogers.listings.data.sync.SyncUploadWorker
import com.rogers.listings.domain.repository.ListingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ListingsDataModule {

    /**
     * Binds the concrete [OfflineFirstListingsRepository] to the domain interface.
     * Presentation and domain layers depend only on [ListingsRepository].
     */
    @Binds
    @Singleton
    abstract fun bindListingsRepository(
        impl: OfflineFirstListingsRepository
    ): ListingsRepository

    companion object {

        @Provides
        @Singleton
        fun provideMarketplaceDatabase(
            @ApplicationContext context: Context
        ): MarketplaceDatabase = Room.databaseBuilder(
            context,
            MarketplaceDatabase::class.java,
            MarketplaceDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration() // safe for this assignment; use AutoMigration in prod
            .build()

        @Provides
        @Singleton
        fun provideListingDao(db: MarketplaceDatabase): ListingDao = db.listingDao()

        @Provides
        @Singleton
        fun provideWorkScheduler(
            @ApplicationContext context: Context
        ): WorkScheduler = object : WorkScheduler {
            override fun schedulePendingUpload() {
                val request = OneTimeWorkRequestBuilder<SyncUploadWorker>()
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build())
                    .addTag(SyncUploadWorker.WORK_TAG)
                    .build()
                WorkManager.getInstance(context).enqueue(request)
            }
        }
    }
}

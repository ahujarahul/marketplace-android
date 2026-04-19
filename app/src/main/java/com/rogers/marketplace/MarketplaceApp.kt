package com.rogers.marketplace

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application class. [HiltAndroidApp] triggers Hilt's code generation and sets up
 * the application-level component as the root of the dependency graph.
 *
 * Implements [Configuration.Provider] so WorkManager uses [HiltWorkerFactory] —
 * this is required for [SyncUploadWorker] to receive its injected dependencies.
 */
@HiltAndroidApp
class MarketplaceApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}

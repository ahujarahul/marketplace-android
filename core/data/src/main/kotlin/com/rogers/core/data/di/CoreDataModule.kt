package com.rogers.core.data.di

import android.content.Context
import com.rogers.core.data.network.HttpClientFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoreDataModule {

    /**
     * Provides a single [HttpClient] instance backed by MockEngine.
     * Swap [HttpClientFactory.create] with an OkHttp-based factory when real endpoints are ready.
     */
    @Provides
    @Singleton
    fun provideHttpClient(
        @ApplicationContext context: Context
    ): HttpClient = HttpClientFactory.create(context)
}

package com.rogers.createlisting.data.di

import com.rogers.createlisting.data.repository.DefaultCreateListingRepository
import com.rogers.createlisting.domain.repository.CreateListingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CreateListingDataModule {

    @Binds
    @Singleton
    abstract fun bindCreateListingRepository(
        impl: DefaultCreateListingRepository
    ): CreateListingRepository
}

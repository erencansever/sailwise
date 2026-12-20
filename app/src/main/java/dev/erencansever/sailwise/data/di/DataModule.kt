package dev.erencansever.sailwise.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.erencansever.sailwise.data.repository.DefaultSailingsRepository
import dev.erencansever.sailwise.data.repository.DefaultTripsRepository
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.repository.TripsRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    @Singleton
    abstract fun bindSailingsRepository(impl: DefaultSailingsRepository): SailingsRepository

    @Binds
    @Singleton
    abstract fun bindTripsRepository(impl: DefaultTripsRepository): TripsRepository
}

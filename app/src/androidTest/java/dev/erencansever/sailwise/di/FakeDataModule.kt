package dev.erencansever.sailwise.di

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import dev.erencansever.sailwise.data.di.DataModule
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.repository.TripsRepository
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.FakeSailingsRepository
import dev.erencansever.sailwise.testing.FakeTripsRepository
import dev.erencansever.sailwise.testing.TestData
import javax.inject.Singleton

/**
 * Replaces the real repositories in every instrumented test: no network, no shared state on the device,
 * deterministic data (Istanbul -> Bursa, daily at 07:30).
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataModule::class])
object FakeDataModule {

    @Provides
    @Singleton
    fun provideSailingsRepository(): SailingsRepository = FakeSailingsRepository().apply {
        sailingsForDate = { date -> SailingScheduler.sailingsOn(date, listOf(TestData.route()), emptyList()) }
    }

    @Provides
    @Singleton
    fun provideTripsRepository(): TripsRepository = FakeTripsRepository()
}

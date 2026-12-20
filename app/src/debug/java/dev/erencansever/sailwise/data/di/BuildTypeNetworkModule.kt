package dev.erencansever.sailwise.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dev.erencansever.sailwise.data.network.NetworkSimulatorInterceptor
import okhttp3.Interceptor
import okhttp3.logging.HttpLoggingInterceptor

@Module
@InstallIn(SingletonComponent::class)
object BuildTypeNetworkModule {
    @Provides
    @ElementsIntoSet
    fun provideDebugInterceptors(simulator: NetworkSimulatorInterceptor): Set<Interceptor> = setOf(
        simulator,
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC },
    )
}

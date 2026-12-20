package dev.erencansever.sailwise.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import okhttp3.Interceptor

@Module
@InstallIn(SingletonComponent::class)
object BuildTypeNetworkModule {
    /** Release builds add no interceptors: no logging of traffic, no simulated failures. */
    @Provides
    @ElementsIntoSet
    fun provideReleaseInterceptors(): Set<Interceptor> = emptySet()
}

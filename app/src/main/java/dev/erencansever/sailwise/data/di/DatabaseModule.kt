package dev.erencansever.sailwise.data.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.erencansever.sailwise.data.local.SailwiseDatabase
import dev.erencansever.sailwise.data.local.dao.CacheDao
import dev.erencansever.sailwise.data.local.dao.TripDao
import javax.inject.Singleton
import kotlin.random.Random

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SailwiseDatabase =
        Room.databaseBuilder(context, SailwiseDatabase::class.java, SailwiseDatabase.NAME).build()

    @Provides
    fun provideCacheDao(database: SailwiseDatabase): CacheDao = database.cacheDao()

    @Provides
    fun provideTripDao(database: SailwiseDatabase): TripDao = database.tripDao()

    @Provides
    fun provideRandom(): Random = Random.Default
}

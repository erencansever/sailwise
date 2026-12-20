package dev.erencansever.sailwise.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.erencansever.sailwise.data.local.dao.CacheDao
import dev.erencansever.sailwise.data.local.dao.TripDao
import dev.erencansever.sailwise.data.local.entity.CachedDocumentEntity
import dev.erencansever.sailwise.data.local.entity.TripEntity

/** Schemas are exported to app/schemas so future versions can be checked with migration tests. */
@Database(
    entities = [CachedDocumentEntity::class, TripEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class SailwiseDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
    abstract fun tripDao(): TripDao

    companion object {
        const val NAME = "sailwise.db"
    }
}

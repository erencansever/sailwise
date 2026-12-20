package dev.erencansever.sailwise.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import dev.erencansever.sailwise.data.local.entity.CachedDocumentEntity
import dev.erencansever.sailwise.data.local.entity.TripEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CacheDao {
    @Upsert
    suspend fun upsert(vararg documents: CachedDocumentEntity)

    @Query("SELECT * FROM cached_documents WHERE `key` = :key")
    suspend fun get(key: String): CachedDocumentEntity?
}

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY departure_epoch_second")
    fun observeAll(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE booking_reference = :bookingReference")
    fun observe(bookingReference: String): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE sailing_id = :sailingId")
    fun observeBySailing(sailingId: String): Flow<TripEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM trips WHERE booking_reference = :bookingReference)")
    suspend fun exists(bookingReference: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(trip: TripEntity)

    @Query("DELETE FROM trips WHERE booking_reference = :bookingReference")
    suspend fun delete(bookingReference: String)
}

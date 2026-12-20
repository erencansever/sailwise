package dev.erencansever.sailwise.testing

import dev.erencansever.sailwise.data.local.dao.CacheDao
import dev.erencansever.sailwise.data.local.dao.TripDao
import dev.erencansever.sailwise.data.local.entity.CachedDocumentEntity
import dev.erencansever.sailwise.data.local.entity.TripEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory DAOs for JVM tests. The real Room queries are covered by instrumented tests (androidTest). */
class FakeCacheDao : CacheDao {
    val documents = mutableMapOf<String, CachedDocumentEntity>()

    override suspend fun upsert(vararg documents: CachedDocumentEntity) {
        documents.forEach { this.documents[it.key] = it }
    }

    override suspend fun get(key: String): CachedDocumentEntity? = documents[key]
}

class FakeTripDao : TripDao {
    val trips = MutableStateFlow<List<TripEntity>>(emptyList())
    val existingReferences = mutableSetOf<String>()

    override fun observeAll(): Flow<List<TripEntity>> = trips.map { list -> list.sortedBy { it.departureEpochSecond } }

    override fun observe(bookingReference: String): Flow<TripEntity?> =
        trips.map { list -> list.find { it.bookingReference == bookingReference } }

    override fun observeBySailing(sailingId: String): Flow<TripEntity?> =
        trips.map { list -> list.find { it.sailingId == sailingId } }

    override suspend fun exists(bookingReference: String): Boolean =
        bookingReference in existingReferences || trips.value.any { it.bookingReference == bookingReference }

    override suspend fun insert(trip: TripEntity) {
        check(!exists(trip.bookingReference)) { "UNIQUE constraint failed" }
        trips.update { it + trip }
    }

    override suspend fun delete(bookingReference: String) {
        trips.update { list -> list.filterNot { it.bookingReference == bookingReference } }
    }
}

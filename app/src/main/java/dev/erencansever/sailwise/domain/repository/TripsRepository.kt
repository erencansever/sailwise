package dev.erencansever.sailwise.domain.repository

import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.Trip
import kotlinx.coroutines.flow.Flow

/** Trips are stored only on the device, so every read is an observable local query. */
interface TripsRepository {
    fun observeTrips(): Flow<List<Trip>>
    fun observeTrip(bookingReference: String): Flow<Trip?>
    fun observeTripForSailing(sailingId: String): Flow<Trip?>

    /** Saves [sailing] for [passengerName] with a new booking reference. Demo only: no real reservation. */
    suspend fun bookTrip(sailing: Sailing, passengerName: String): Trip
    suspend fun deleteTrip(bookingReference: String)

    /** Puts back a trip that was just deleted (undo). */
    suspend fun restoreTrip(trip: Trip)
}

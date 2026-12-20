package dev.erencansever.sailwise.testing

import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.domain.repository.TripsRepository
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [TripsRepository] that behaves like Room: every change is emitted to observers. */
class FakeTripsRepository : TripsRepository {

    val trips = MutableStateFlow<List<Trip>>(emptyList())
    private var counter = 0

    override fun observeTrips(): Flow<List<Trip>> = trips

    override fun observeTrip(bookingReference: String): Flow<Trip?> =
        trips.map { list -> list.find { it.bookingReference == bookingReference } }

    override fun observeTripForSailing(sailingId: String): Flow<Trip?> =
        trips.map { list -> list.find { it.sailingId == sailingId } }

    override suspend fun bookTrip(sailing: Sailing, passengerName: String): Trip {
        val trip = Trip(
            bookingReference = "SLW-TEST%02d".format(++counter),
            passengerName = passengerName.trim(),
            sailingId = sailing.id,
            origin = sailing.route.origin,
            destination = sailing.route.destination,
            vesselName = sailing.route.vesselName,
            departure = sailing.scheduledDeparture,
            duration = sailing.route.duration,
            bookedAt = Instant.EPOCH,
        )
        trips.update { it + trip }
        return trip
    }

    override suspend fun deleteTrip(bookingReference: String) {
        trips.update { list -> list.filterNot { it.bookingReference == bookingReference } }
    }

    override suspend fun restoreTrip(trip: Trip) {
        trips.update { it + trip }
    }
}

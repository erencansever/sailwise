package dev.erencansever.sailwise.data.repository

import dev.erencansever.sailwise.data.local.dao.TripDao
import dev.erencansever.sailwise.data.local.toDomain
import dev.erencansever.sailwise.data.local.toEntity
import dev.erencansever.sailwise.domain.booking.BookingReferenceGenerator
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.domain.repository.TripsRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultTripsRepository @Inject constructor(
    private val tripDao: TripDao,
    private val referenceGenerator: BookingReferenceGenerator,
    private val clock: Clock,
) : TripsRepository {

    override fun observeTrips(): Flow<List<Trip>> = tripDao.observeAll().map { trips -> trips.map { it.toDomain() } }

    override fun observeTrip(bookingReference: String): Flow<Trip?> =
        tripDao.observe(bookingReference).map { it?.toDomain() }

    override fun observeTripForSailing(sailingId: String): Flow<Trip?> =
        tripDao.observeBySailing(sailingId).map { it?.toDomain() }

    override suspend fun bookTrip(sailing: Sailing, passengerName: String): Trip {
        val trip = Trip(
            bookingReference = newReference(),
            passengerName = passengerName.trim(),
            sailingId = sailing.id,
            origin = sailing.route.origin,
            destination = sailing.route.destination,
            vesselName = sailing.route.vesselName,
            departure = sailing.scheduledDeparture,
            duration = sailing.route.duration,
            bookedAt = clock.instant(),
        )
        tripDao.insert(trip.toEntity())
        return trip
    }

    override suspend fun deleteTrip(bookingReference: String) = tripDao.delete(bookingReference)

    override suspend fun restoreTrip(trip: Trip) = tripDao.insert(trip.toEntity())

    /** 31^6 ≈ 887 million references: collisions are rare, but never silently overwrite a trip. */
    private suspend fun newReference(): String {
        repeat(MAX_ATTEMPTS) {
            val reference = referenceGenerator.next()
            if (!tripDao.exists(reference)) return reference
        }
        error("Could not generate a unique booking reference")
    }

    private companion object {
        const val MAX_ATTEMPTS = 5
    }
}

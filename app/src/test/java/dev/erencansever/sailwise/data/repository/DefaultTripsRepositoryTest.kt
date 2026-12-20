package dev.erencansever.sailwise.data.repository

import dev.erencansever.sailwise.domain.booking.BookingReferenceGenerator
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.FakeTripDao
import dev.erencansever.sailwise.testing.TestData
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DefaultTripsRepositoryTest {

    private val dao = FakeTripDao()
    private val clock = Clock.fixed(Instant.parse("2026-12-20T07:00:00Z"), ZoneId.of("UTC"))
    private val repository = DefaultTripsRepository(dao, BookingReferenceGenerator(Random(1)), clock)
    private val sailing = SailingScheduler.sailingsOn(
        LocalDate.of(2026, 12, 20),
        listOf(TestData.route(id = "dov-cal", durationMinutes = 90).copy(origin = TestData.dover, destination = TestData.calais)),
        emptyList(),
    ).single()

    @Test
    fun `booked trip round-trips through the database model unchanged`() = runTest {
        val booked = repository.bookTrip(sailing, " Eren ")

        val stored = repository.observeTrip(booked.bookingReference).first()

        assertEquals(booked, stored)
        assertEquals("Eren", stored?.passengerName)
        assertEquals(clock.instant(), stored?.bookedAt)
        // Time zones survive storage: arrival is still in Calais' local time.
        assertEquals(sailing.scheduledArrival, stored?.arrival)
    }

    @Test
    fun `a reference that already exists is never reused`() = runTest {
        val taken = BookingReferenceGenerator(Random(1)).next()
        dao.existingReferences += taken

        val booked = repository.bookTrip(sailing, "Eren")

        assertNotEquals(taken, booked.bookingReference)
    }

    @Test
    fun `delete and restore`() = runTest {
        val trip = repository.bookTrip(sailing, "Eren")

        repository.deleteTrip(trip.bookingReference)
        assertEquals(emptyList<Any>(), repository.observeTrips().first())

        repository.restoreTrip(trip)
        assertEquals(listOf(trip), repository.observeTrips().first())
    }
}

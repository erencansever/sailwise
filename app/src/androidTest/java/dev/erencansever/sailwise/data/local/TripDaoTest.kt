package dev.erencansever.sailwise.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.erencansever.sailwise.data.local.dao.TripDao
import dev.erencansever.sailwise.data.local.entity.PortEntity
import dev.erencansever.sailwise.data.local.entity.TripEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the real SQL on a device or emulator against an in-memory database. */
@RunWith(AndroidJUnit4::class)
class TripDaoTest {

    private lateinit var database: SailwiseDatabase
    private lateinit var dao: TripDao

    private val port = PortEntity("TRYNK", "Yenikapı", "Istanbul", "TR", "Europe/Istanbul")

    private fun trip(reference: String, sailingId: String, departure: Long) = TripEntity(
        bookingReference = reference,
        passengerName = "Eren",
        sailingId = sailingId,
        origin = port,
        destination = port.copy(code = "TRGZY", city = "Bursa"),
        vesselName = "MV Test",
        departureEpochSecond = departure,
        durationMinutes = 105,
        bookedAtEpochMillis = 0,
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SailwiseDatabase::class.java).build()
        dao = database.tripDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun observeAll_isOrderedByDeparture() = runTest {
        dao.insert(trip("SLW-BBBBBB", "late", departure = 2_000))
        dao.insert(trip("SLW-AAAAAA", "early", departure = 1_000))

        assertEquals(listOf("early", "late"), dao.observeAll().first().map { it.sailingId })
    }

    @Test
    fun embeddedPorts_roundTrip() = runTest {
        val trip = trip("SLW-AAAAAA", "s1", 1_000)
        dao.insert(trip)

        assertEquals(trip, dao.observe("SLW-AAAAAA").first())
        assertEquals(trip, dao.observeBySailing("s1").first())
    }

    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun sameSailingCannotBeBookedTwice() = runTest {
        dao.insert(trip("SLW-AAAAAA", "s1", 1_000))
        dao.insert(trip("SLW-BBBBBB", "s1", 1_000))
    }

    @Test
    fun existsAndDelete() = runTest {
        dao.insert(trip("SLW-AAAAAA", "s1", 1_000))
        assertTrue(dao.exists("SLW-AAAAAA"))

        dao.delete("SLW-AAAAAA")

        assertFalse(dao.exists("SLW-AAAAAA"))
        assertNull(dao.observe("SLW-AAAAAA").first())
    }
}

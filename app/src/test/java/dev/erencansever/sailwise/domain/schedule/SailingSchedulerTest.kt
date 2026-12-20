package dev.erencansever.sailwise.domain.schedule

import dev.erencansever.sailwise.domain.model.Departure
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.model.StatusUpdate
import dev.erencansever.sailwise.testing.TestData
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SailingSchedulerTest {

    private val sunday = LocalDate.of(2026, 12, 20)
    private val monday = LocalDate.of(2026, 12, 21)

    @Test
    fun `only departures that run on the given weekday are generated`() {
        val route = TestData.route(
            departures = listOf(
                Departure(LocalTime.of(8, 0), setOf(MONDAY)),
                Departure(LocalTime.of(17, 0), setOf(SATURDAY, SUNDAY)),
            ),
        )

        val sundaySailings = SailingScheduler.sailingsOn(sunday, listOf(route), emptyList())
        val mondaySailings = SailingScheduler.sailingsOn(monday, listOf(route), emptyList())

        assertEquals(listOf(LocalTime.of(17, 0)), sundaySailings.map { it.scheduledDeparture.toLocalTime() })
        assertEquals(listOf(LocalTime.of(8, 0)), mondaySailings.map { it.scheduledDeparture.toLocalTime() })
    }

    @Test
    fun `sailings without a status update are on time and arrival adds the route duration`() {
        val sailing = SailingScheduler.sailingsOn(sunday, listOf(TestData.route(durationMinutes = 105)), emptyList()).single()

        assertEquals(SailingStatus.OnTime, sailing.status)
        assertEquals(LocalTime.of(9, 15), sailing.scheduledArrival.toLocalTime())
        assertEquals("ist-bur-20261220-0730", sailing.id)
    }

    @Test
    fun `status updates are matched by route and departure time`() {
        val route = TestData.route(
            departures = listOf(
                Departure(LocalTime.of(7, 30), setOf(SUNDAY)),
                Departure(LocalTime.of(18, 30), setOf(SUNDAY)),
            ),
        )
        val delayed = SailingStatus.Delayed(Duration.ofMinutes(25), "Wind")
        val updates = listOf(
            StatusUpdate("ist-bur", LocalTime.of(18, 30), delayed),
            StatusUpdate("other-route", LocalTime.of(7, 30), SailingStatus.Cancelled(null)),
        )

        val (morning, evening) = SailingScheduler.sailingsOn(sunday, listOf(route), updates)

        assertEquals(SailingStatus.OnTime, morning.status)
        assertEquals(delayed, evening.status)
        assertEquals(LocalTime.of(18, 55), evening.expectedDeparture.toLocalTime())
    }

    @Test
    fun `sailings are sorted by real instant across time zones`() {
        // 09:00 in London is 12:00 in Istanbul, so the Istanbul 10:00 sailing leaves first.
        val istanbul = TestData.route(id = "ist", departures = listOf(Departure(LocalTime.of(10, 0), setOf(SUNDAY))))
        val london = TestData.route(
            id = "dov",
            zone = "Europe/London",
            departures = listOf(Departure(LocalTime.of(9, 0), setOf(SUNDAY))),
        )

        val ids = SailingScheduler.sailingsOn(sunday, listOf(london, istanbul), emptyList()).map { it.route.id }

        assertEquals(listOf("ist", "dov"), ids)
    }

    @Test
    fun `arrival is shown in the destination port's time zone`() {
        // Dover 10:00 GMT + 90 min = 11:30 GMT = 12:30 in Calais (CET).
        val doverCalais = TestData.route(id = "dov-cal", durationMinutes = 90).copy(
            origin = TestData.dover,
            destination = TestData.calais,
            departures = listOf(Departure(LocalTime.of(10, 0), setOf(SUNDAY))),
        )

        val sailing = SailingScheduler.sailingsOn(sunday, listOf(doverCalais), emptyList()).single()

        assertEquals(LocalTime.of(10, 0), sailing.scheduledDeparture.toLocalTime())
        assertEquals(LocalTime.of(12, 30), sailing.scheduledArrival.toLocalTime())
        assertEquals(ZoneId.of("Europe/Paris"), sailing.scheduledArrival.zone)
    }

    @Test
    fun `status feed timestamp is attached to every sailing`() {
        val updatedAt = Instant.parse("2026-12-20T09:00:00Z")

        val sailing = SailingScheduler.sailingsOn(sunday, listOf(TestData.route()), emptyList(), updatedAt).single()

        assertEquals(updatedAt, sailing.statusUpdatedAt)
    }

    @Test
    fun `status updates apply only to sailings on the feed's own date`() {
        val delayed = SailingStatus.Delayed(Duration.ofMinutes(25), null)
        val updates = listOf(StatusUpdate("ist-bur", LocalTime.of(7, 30), delayed))
        val updatedAt = Instant.parse("2026-12-20T05:00:00Z") // Sunday 08:00 in Istanbul

        val sunday = SailingScheduler.sailingsOn(sunday, listOf(TestData.route()), updates, updatedAt).single()
        val monday = SailingScheduler.sailingsOn(monday, listOf(TestData.route()), updates, updatedAt).single()

        assertEquals(delayed, sunday.status)
        assertEquals(updatedAt, sunday.statusUpdatedAt)
        assertEquals("tomorrow is not affected by today's delay", SailingStatus.OnTime, monday.status)
        assertEquals(null, monday.statusUpdatedAt)
    }

    @Test
    fun `no routes produce no sailings`() {
        assertTrue(SailingScheduler.sailingsOn(sunday, emptyList(), emptyList()).isEmpty())
    }
}

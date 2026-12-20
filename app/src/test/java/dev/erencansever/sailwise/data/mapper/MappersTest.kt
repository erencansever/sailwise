package dev.erencansever.sailwise.data.mapper

import dev.erencansever.sailwise.data.remote.dto.DepartureDto
import dev.erencansever.sailwise.data.remote.dto.PortDto
import dev.erencansever.sailwise.data.remote.dto.PriceDto
import dev.erencansever.sailwise.data.remote.dto.RouteDto
import dev.erencansever.sailwise.data.remote.dto.SailingStatusDto
import dev.erencansever.sailwise.domain.model.SailingStatus
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.util.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {

    private fun port(timeZone: String = "Europe/Istanbul") = PortDto("TRYNK", "Yenikapı", "Istanbul", "TR", timeZone)

    private fun routeDto(timeZone: String = "Europe/Istanbul", days: List<Int> = listOf(1, 7)) = RouteDto(
        id = "ist-bur",
        origin = port(timeZone),
        destination = port(),
        durationMinutes = 105,
        vessel = "MV Marmara Star",
        departures = listOf(DepartureDto("07:30", days)),
        priceFrom = PriceDto(45000, "TRY"),
    )

    @Test
    fun `route dto maps to domain`() {
        val route = routeDto().toDomain()

        assertEquals(Duration.ofMinutes(105), route.duration)
        assertEquals(ZoneId.of("Europe/Istanbul"), route.origin.zoneId)
        assertEquals(route.origin.zoneId, route.zoneId)
        assertEquals(LocalTime.of(7, 30), route.departures.single().time)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY), route.departures.single().days)
        assertEquals(45000L, route.priceFrom?.amountMinor)
        assertEquals(Currency.getInstance("TRY"), route.priceFrom?.currency)
    }

    @Test(expected = DateTimeException::class)
    fun `invalid time zone is rejected`() {
        routeDto(timeZone = "Mars/Olympus").toDomain()
    }

    @Test(expected = DateTimeException::class)
    fun `invalid weekday number is rejected`() {
        routeDto(days = listOf(8)).toDomain()
    }

    @Test
    fun `known statuses map to domain`() {
        val delayed = SailingStatusDto("ist-bur", "18:30", "DELAYED", delayMinutes = 25, reason = "Wind").toDomainOrNull()
        val cancelled = SailingStatusDto("ist-bur", "07:30", "CANCELLED", reason = "Storm").toDomainOrNull()

        assertEquals(SailingStatus.Delayed(Duration.ofMinutes(25), "Wind"), delayed?.status)
        assertEquals(LocalTime.of(18, 30), delayed?.departureTime)
        assertEquals(SailingStatus.Cancelled("Storm"), cancelled?.status)
    }

    @Test
    fun `unknown status is ignored instead of crashing`() {
        assertNull(SailingStatusDto("ist-bur", "07:30", "BOARDING").toDomainOrNull())
    }
}

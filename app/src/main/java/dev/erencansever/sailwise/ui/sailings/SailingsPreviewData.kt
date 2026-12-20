package dev.erencansever.sailwise.ui.sailings

import dev.erencansever.sailwise.domain.model.Departure
import dev.erencansever.sailwise.domain.model.Money
import dev.erencansever.sailwise.domain.model.Port
import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingStatus
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Currency

/** Sample data for Compose previews only. */
internal object SailingsPreviewData {
    private val date = LocalDate.of(2026, 12, 20)

    private fun route(id: String, from: Port, to: Port, minutes: Long, vessel: String, price: Money?) = Route(
        id = id, origin = from, destination = to, duration = Duration.ofMinutes(minutes), vesselName = vessel,
        departures = listOf(Departure(LocalTime.NOON, DayOfWeek.entries.toSet())), priceFrom = price,
    )

    private fun sailing(route: Route, time: LocalTime, status: SailingStatus) = Sailing(
        id = "${route.id}-$time", route = route,
        scheduledDeparture = ZonedDateTime.of(date, time, route.zoneId), status = status,
        statusUpdatedAt = statusUpdatedAt,
    )

    private val istanbul = Port("TRYNK", "Yenikapı Ferry Terminal", "Istanbul", "TR", ZoneId.of("Europe/Istanbul"))
    private val bursa = Port("TRGZY", "Güzelyalı Ferry Terminal", "Bursa", "TR", ZoneId.of("Europe/Istanbul"))
    private val copenhagen = Port("DKCPH", "Copenhagen Ferry Terminal", "Copenhagen", "DK", ZoneId.of("Europe/Copenhagen"))
    private val oslo = Port("NOOSL", "Oslo Ferry Terminal", "Oslo", "NO", ZoneId.of("Europe/Oslo"))
    private val dover = Port("GBDVR", "Port of Dover", "Dover", "GB", ZoneId.of("Europe/London"))
    private val calais = Port("FRCQF", "Port of Calais", "Calais", "FR", ZoneId.of("Europe/Paris"))

    val statusUpdatedAt: java.time.Instant = java.time.Instant.parse("2026-12-20T09:00:00Z")

    val sailings = listOf(
        sailing(
            route("ist-bur", istanbul, bursa, 105, "MV Marmara Star", Money(45000, Currency.getInstance("TRY"))),
            LocalTime.of(7, 30), SailingStatus.OnTime,
        ),
        sailing(
            route("cph-osl", copenhagen, oslo, 1020, "MV Nordic Crown", Money(12900, Currency.getInstance("EUR"))),
            LocalTime.of(16, 30), SailingStatus.Delayed(Duration.ofMinutes(40), "Late arrival of the inbound sailing"),
        ),
        sailing(
            route("dov-cal", dover, calais, 90, "MV Channel Spirit", Money(4900, Currency.getInstance("GBP"))),
            LocalTime.of(10, 0), SailingStatus.Cancelled("Technical issue with the vessel"),
        ),
    )
}

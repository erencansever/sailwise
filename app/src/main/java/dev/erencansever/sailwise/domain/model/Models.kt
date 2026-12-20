package dev.erencansever.sailwise.domain.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Currency

data class Port(
    val code: String,
    val name: String,
    val city: String,
    val countryCode: String,
)

/** A scheduled departure in the weekly timetable, in the route's local time zone. */
data class Departure(
    val time: LocalTime,
    val days: Set<DayOfWeek>,
)

data class Money(
    val amountMinor: Long,
    val currency: Currency,
)

data class Route(
    val id: String,
    val origin: Port,
    val destination: Port,
    val duration: Duration,
    val vesselName: String,
    val zoneId: ZoneId,
    val departures: List<Departure>,
    val priceFrom: Money?,
)

sealed interface SailingStatus {
    data object OnTime : SailingStatus
    data class Delayed(val delay: Duration, val reason: String?) : SailingStatus
    data class Cancelled(val reason: String?) : SailingStatus
}

/** A live status override for one departure of a route, as published by the status feed. */
data class StatusUpdate(
    val routeId: String,
    val departureTime: LocalTime,
    val status: SailingStatus,
)

/** A concrete sailing on a specific date. */
data class Sailing(
    val id: String,
    val route: Route,
    val scheduledDeparture: ZonedDateTime,
    val status: SailingStatus,
) {
    val scheduledArrival: ZonedDateTime get() = scheduledDeparture.plus(route.duration)

    /** Departure time passengers should expect, including any announced delay. */
    val expectedDeparture: ZonedDateTime
        get() = when (status) {
            is SailingStatus.Delayed -> scheduledDeparture.plus(status.delay)
            else -> scheduledDeparture
        }

    /** Arrival time passengers should expect, including any announced delay. */
    val expectedArrival: ZonedDateTime get() = expectedDeparture.plus(route.duration)
}

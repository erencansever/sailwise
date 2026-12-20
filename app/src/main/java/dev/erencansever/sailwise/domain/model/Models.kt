package dev.erencansever.sailwise.domain.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Currency

data class Port(
    val code: String,
    val name: String,
    val city: String,
    val countryCode: String,
    /** Local time zone of the port: departures are shown in the origin's, arrivals in the destination's. */
    val zoneId: ZoneId,
)

/** A scheduled departure in the weekly timetable, in the origin port's local time. */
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
    val departures: List<Departure>,
    val priceFrom: Money?,
) {
    /** Timetable times are expressed in the origin port's time zone. */
    val zoneId: ZoneId get() = origin.zoneId
}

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
    /** When the live status feed was last updated; null if unknown. */
    val statusUpdatedAt: Instant? = null,
) {
    /** In the destination port's local time. */
    val scheduledArrival: ZonedDateTime get() = arrivalAfter(scheduledDeparture)

    /** Departure time passengers should expect, including any announced delay. */
    val expectedDeparture: ZonedDateTime
        get() = when (status) {
            is SailingStatus.Delayed -> scheduledDeparture.plus(status.delay)
            else -> scheduledDeparture
        }

    /** Arrival time passengers should expect, including any announced delay, in the destination's local time. */
    val expectedArrival: ZonedDateTime get() = arrivalAfter(expectedDeparture)

    private fun arrivalAfter(departure: ZonedDateTime): ZonedDateTime =
        departure.plus(route.duration).withZoneSameInstant(route.destination.zoneId)
}

/** Sailings for a date, and whether they came from the offline cache. */
data class SailingsSnapshot(
    val sailings: List<Sailing>,
    /** When the cached data was fetched; null if it is fresh from the network. */
    val cachedAt: Instant? = null,
)

/**
 * A trip saved by the user. Holds its own copy of the sailing's details so that
 * the boarding pass works offline, even if the timetable is not cached.
 */
data class Trip(
    val bookingReference: String,
    val passengerName: String,
    val sailingId: String,
    val origin: Port,
    val destination: Port,
    val vesselName: String,
    /** Scheduled departure, in the origin port's local time. */
    val departure: ZonedDateTime,
    val duration: Duration,
    val bookedAt: Instant,
) {
    /** Scheduled arrival, in the destination port's local time. */
    val arrival: ZonedDateTime get() = departure.plus(duration).withZoneSameInstant(destination.zoneId)
}

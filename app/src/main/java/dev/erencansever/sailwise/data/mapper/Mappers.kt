package dev.erencansever.sailwise.data.mapper

import dev.erencansever.sailwise.data.remote.dto.DepartureDto
import dev.erencansever.sailwise.data.remote.dto.PortDto
import dev.erencansever.sailwise.data.remote.dto.PriceDto
import dev.erencansever.sailwise.data.remote.dto.RouteDto
import dev.erencansever.sailwise.data.remote.dto.SailingStatusDto
import dev.erencansever.sailwise.data.remote.dto.StatusFeedDto
import dev.erencansever.sailwise.domain.model.Departure
import dev.erencansever.sailwise.domain.model.Money
import dev.erencansever.sailwise.domain.model.Port
import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.model.StatusUpdate
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Currency

/*
 * DTO -> domain mapping. Invalid values (bad time zone, time or currency) throw
 * DateTimeException / IllegalArgumentException, which the repository reports as DataError.Parsing.
 */

fun PortDto.toDomain() = Port(
    code = code,
    name = name,
    city = city,
    countryCode = country,
    zoneId = ZoneId.of(timeZone),
)

fun DepartureDto.toDomain() = Departure(
    time = LocalTime.parse(time),
    days = days.mapTo(mutableSetOf()) { DayOfWeek.of(it) },
)

fun PriceDto.toDomain() = Money(amountMinor = amountMinor, currency = Currency.getInstance(currency))

fun RouteDto.toDomain() = Route(
    id = id,
    origin = origin.toDomain(),
    destination = destination.toDomain(),
    duration = Duration.ofMinutes(durationMinutes),
    vesselName = vessel,
    departures = departures.map { it.toDomain() },
    priceFrom = priceFrom?.toDomain(),
)

fun StatusFeedDto.updatedAtInstant(): Instant = Instant.parse(updatedAt)

/** Returns null for status values this app version does not know, so the API can add new ones safely. */
fun SailingStatusDto.toDomainOrNull(): StatusUpdate? {
    val status = when (status) {
        "ON_TIME" -> SailingStatus.OnTime
        "DELAYED" -> SailingStatus.Delayed(Duration.ofMinutes(delayMinutes ?: 0), reason)
        "CANCELLED" -> SailingStatus.Cancelled(reason)
        else -> return null
    }
    return StatusUpdate(routeId = routeId, departureTime = LocalTime.parse(departureTime), status = status)
}

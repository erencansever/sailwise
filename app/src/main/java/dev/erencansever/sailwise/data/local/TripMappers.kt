package dev.erencansever.sailwise.data.local

import dev.erencansever.sailwise.data.local.entity.PortEntity
import dev.erencansever.sailwise.data.local.entity.TripEntity
import dev.erencansever.sailwise.domain.model.Port
import dev.erencansever.sailwise.domain.model.Trip
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

fun Port.toEntity() = PortEntity(code = code, name = name, city = city, countryCode = countryCode, timeZone = zoneId.id)

fun PortEntity.toDomain() = Port(code = code, name = name, city = city, countryCode = countryCode, zoneId = ZoneId.of(timeZone))

fun Trip.toEntity() = TripEntity(
    bookingReference = bookingReference,
    passengerName = passengerName,
    sailingId = sailingId,
    origin = origin.toEntity(),
    destination = destination.toEntity(),
    vesselName = vesselName,
    departureEpochSecond = departure.toEpochSecond(),
    durationMinutes = duration.toMinutes(),
    bookedAtEpochMillis = bookedAt.toEpochMilli(),
)

fun TripEntity.toDomain(): Trip {
    val origin = origin.toDomain()
    return Trip(
        bookingReference = bookingReference,
        passengerName = passengerName,
        sailingId = sailingId,
        origin = origin,
        destination = destination.toDomain(),
        vesselName = vesselName,
        departure = Instant.ofEpochSecond(departureEpochSecond).atZone(origin.zoneId),
        duration = Duration.ofMinutes(durationMinutes),
        bookedAt = Instant.ofEpochMilli(bookedAtEpochMillis),
    )
}

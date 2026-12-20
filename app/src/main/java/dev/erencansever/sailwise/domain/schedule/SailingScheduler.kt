package dev.erencansever.sailwise.domain.schedule

import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.model.StatusUpdate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Turns weekly timetables into concrete sailings for a date and applies live status updates.
 * Pure Kotlin with no Android or I/O dependencies, so it is fully unit-testable.
 */
object SailingScheduler {

    private val idDate = DateTimeFormatter.BASIC_ISO_DATE
    private val idTime = DateTimeFormatter.ofPattern("HHmm")

    fun sailingsOn(
        date: LocalDate,
        routes: List<Route>,
        statusUpdates: List<StatusUpdate>,
        statusUpdatedAt: Instant? = null,
    ): List<Sailing> {
        val statusByKey: Map<Pair<String, LocalTime>, SailingStatus> =
            statusUpdates.associate { (it.routeId to it.departureTime) to it.status }

        return routes
            .flatMap { route ->
                route.departures
                    .filter { date.dayOfWeek in it.days }
                    .map { departure ->
                        Sailing(
                            id = "${route.id}-${date.format(idDate)}-${departure.time.format(idTime)}",
                            route = route,
                            scheduledDeparture = ZonedDateTime.of(date, departure.time, route.zoneId),
                            status = statusByKey[route.id to departure.time] ?: SailingStatus.OnTime,
                            statusUpdatedAt = statusUpdatedAt,
                        )
                    }
            }
            .sortedBy { it.scheduledDeparture.toInstant() }
    }
}

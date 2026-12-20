package dev.erencansever.sailwise.testing

import dev.erencansever.sailwise.domain.model.Departure
import dev.erencansever.sailwise.domain.model.Port
import dev.erencansever.sailwise.domain.model.Route
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId

object TestData {
    val istanbul = Port("TRYNK", "Yenikapı Ferry Terminal", "Istanbul", "TR")
    val bursa = Port("TRGZY", "Güzelyalı Ferry Terminal", "Bursa", "TR")
    val dover = Port("GBDVR", "Port of Dover", "Dover", "GB")
    val calais = Port("FRCQF", "Port of Calais", "Calais", "FR")

    fun route(
        id: String = "ist-bur",
        zone: String = "Europe/Istanbul",
        durationMinutes: Long = 105,
        departures: List<Departure> = listOf(Departure(LocalTime.of(7, 30), DayOfWeek.entries.toSet())),
    ) = Route(
        id = id,
        origin = istanbul,
        destination = bursa,
        duration = Duration.ofMinutes(durationMinutes),
        vesselName = "MV Test",
        zoneId = ZoneId.of(zone),
        departures = departures,
        priceFrom = null,
    )
}

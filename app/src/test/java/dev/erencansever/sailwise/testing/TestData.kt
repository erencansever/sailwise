package dev.erencansever.sailwise.testing

import dev.erencansever.sailwise.domain.model.Departure
import dev.erencansever.sailwise.domain.model.Port
import dev.erencansever.sailwise.domain.model.Route
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId

object TestData {
    val istanbul = Port("TRYNK", "Yenikapı Ferry Terminal", "Istanbul", "TR", ZoneId.of("Europe/Istanbul"))
    val bursa = Port("TRGZY", "Güzelyalı Ferry Terminal", "Bursa", "TR", ZoneId.of("Europe/Istanbul"))
    val dover = Port("GBDVR", "Port of Dover", "Dover", "GB", ZoneId.of("Europe/London"))
    val calais = Port("FRCQF", "Port of Calais", "Calais", "FR", ZoneId.of("Europe/Paris"))

    /** Istanbul -> Bursa by default; [zone] moves both ports into another time zone. */
    fun route(
        id: String = "ist-bur",
        zone: String = "Europe/Istanbul",
        durationMinutes: Long = 105,
        departures: List<Departure> = listOf(Departure(LocalTime.of(7, 30), DayOfWeek.entries.toSet())),
    ) = Route(
        id = id,
        origin = istanbul.copy(zoneId = ZoneId.of(zone)),
        destination = bursa.copy(zoneId = ZoneId.of(zone)),
        duration = Duration.ofMinutes(durationMinutes),
        vesselName = "MV Test",
        departures = departures,
        priceFrom = null,
    )
}

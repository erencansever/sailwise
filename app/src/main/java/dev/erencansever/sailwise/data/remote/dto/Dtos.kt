package dev.erencansever.sailwise.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Wire format of the mock API. Kept separate from domain models so API changes stay in the data layer. */

@Serializable
data class PortDto(
    val code: String,
    val name: String,
    val city: String,
    val country: String,
    @SerialName("time_zone") val timeZone: String,
)

@Serializable
data class DepartureDto(
    val time: String,
    val days: List<Int>,
)

@Serializable
data class PriceDto(
    @SerialName("amount_minor") val amountMinor: Long,
    val currency: String,
)

@Serializable
data class RouteDto(
    val id: String,
    val origin: PortDto,
    val destination: PortDto,
    @SerialName("duration_minutes") val durationMinutes: Long,
    val vessel: String,
    val departures: List<DepartureDto>,
    @SerialName("price_from") val priceFrom: PriceDto? = null,
)

@Serializable
data class StatusFeedDto(
    @SerialName("updated_at") val updatedAt: String,
    val sailings: List<SailingStatusDto>,
)

@Serializable
data class SailingStatusDto(
    @SerialName("route_id") val routeId: String,
    @SerialName("departure_time") val departureTime: String,
    val status: String,
    @SerialName("delay_minutes") val delayMinutes: Long? = null,
    val reason: String? = null,
)

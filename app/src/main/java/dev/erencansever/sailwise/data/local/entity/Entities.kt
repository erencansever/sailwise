package dev.erencansever.sailwise.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * The last successful API responses, stored as JSON documents. The timetable is small, always read
 * as a whole and its schema belongs to the API, so a document cache is simpler than mirroring it in tables.
 */
@Entity(tableName = "cached_documents")
data class CachedDocumentEntity(
    @PrimaryKey val key: String,
    val body: String,
    @ColumnInfo(name = "fetched_at_epoch_millis") val fetchedAtEpochMillis: Long,
)

data class PortEntity(
    val code: String,
    val name: String,
    val city: String,
    @ColumnInfo(name = "country_code") val countryCode: String,
    @ColumnInfo(name = "time_zone") val timeZone: String,
)

/** Trips are first-class data the user owns: real columns, an index and observable queries. */
@Entity(
    tableName = "trips",
    indices = [Index(value = ["sailing_id"], unique = true)], // one booking per sailing
)
data class TripEntity(
    @PrimaryKey @ColumnInfo(name = "booking_reference") val bookingReference: String,
    @ColumnInfo(name = "passenger_name") val passengerName: String,
    @ColumnInfo(name = "sailing_id") val sailingId: String,
    @Embedded(prefix = "origin_") val origin: PortEntity,
    @Embedded(prefix = "destination_") val destination: PortEntity,
    @ColumnInfo(name = "vessel_name") val vesselName: String,
    @ColumnInfo(name = "departure_epoch_second") val departureEpochSecond: Long,
    @ColumnInfo(name = "duration_minutes") val durationMinutes: Long,
    @ColumnInfo(name = "booked_at_epoch_millis") val bookedAtEpochMillis: Long,
)

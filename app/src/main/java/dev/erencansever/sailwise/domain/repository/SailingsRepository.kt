package dev.erencansever.sailwise.domain.repository

import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingsSnapshot
import dev.erencansever.sailwise.domain.result.DataResult
import java.time.LocalDate

interface SailingsRepository {
    suspend fun getRoutes(): DataResult<List<Route>>

    /**
     * All sailings departing on [date] (in each origin port's local time), sorted by departure.
     * Network first; if the network fails and a cached timetable exists, returns the cached
     * data with [SailingsSnapshot.cachedAt] set instead of an error.
     */
    suspend fun getSailings(date: LocalDate): DataResult<SailingsSnapshot>

    /** A single sailing by id, or `Success(null)` if it does not exist (e.g. a stale link). */
    suspend fun getSailing(date: LocalDate, sailingId: String): DataResult<SailingWithSource?>
}

data class SailingWithSource(val sailing: Sailing, val cachedAt: java.time.Instant?)

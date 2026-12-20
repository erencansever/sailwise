package dev.erencansever.sailwise.domain.repository

import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.result.DataResult
import java.time.LocalDate

interface SailingsRepository {
    suspend fun getRoutes(): DataResult<List<Route>>

    /** All sailings departing on [date] (in each route's local time zone), sorted by departure. */
    suspend fun getSailings(date: LocalDate): DataResult<List<Sailing>>
}

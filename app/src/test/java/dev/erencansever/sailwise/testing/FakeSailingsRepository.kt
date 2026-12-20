package dev.erencansever.sailwise.testing

import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.result.map
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred

/**
 * Test double for [SailingsRepository].
 * By default answers immediately with [defaultResult]; with [holdResponses] each request waits
 * until the test calls [respond], which makes loading states and race conditions testable.
 */
class FakeSailingsRepository : SailingsRepository {

    val requestedDates = mutableListOf<LocalDate>()
    var defaultResult: DataResult<List<Sailing>> = DataResult.Success(emptyList())
    var holdResponses = false

    private val pending = mutableMapOf<LocalDate, CompletableDeferred<DataResult<List<Sailing>>>>()

    fun respond(date: LocalDate, result: DataResult<List<Sailing>>) {
        pending.getValue(date).complete(result)
    }

    override suspend fun getRoutes(): DataResult<List<Route>> = DataResult.Success(emptyList())

    override suspend fun getSailings(date: LocalDate): DataResult<List<Sailing>> {
        requestedDates += date
        if (!holdResponses) return defaultResult
        return CompletableDeferred<DataResult<List<Sailing>>>().also { pending[date] = it }.await()
    }

    override suspend fun getSailing(date: LocalDate, sailingId: String): DataResult<Sailing?> =
        getSailings(date).map { sailings -> sailings.find { it.id == sailingId } }
}

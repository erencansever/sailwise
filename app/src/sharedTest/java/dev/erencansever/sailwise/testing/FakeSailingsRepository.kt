package dev.erencansever.sailwise.testing

import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingsSnapshot
import dev.erencansever.sailwise.domain.repository.SailingWithSource
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.result.map
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred

/**
 * Test double for [SailingsRepository].
 * By default answers immediately with [defaultResult]; with [holdResponses] each request waits
 * until the test calls [respond], which makes loading states and race conditions testable.
 * Set [cachedAt] to simulate data served from the offline cache.
 * Shared by JVM unit tests and instrumented tests (src/sharedTest).
 */
class FakeSailingsRepository : SailingsRepository {

    val requestedDates = mutableListOf<LocalDate>()
    var defaultResult: DataResult<List<Sailing>> = DataResult.Success(emptyList())

    /** When set, answers with the sailings this function builds for the requested date (overrides [defaultResult]). */
    var sailingsForDate: ((LocalDate) -> List<Sailing>)? = null
    var cachedAt: Instant? = null
    var holdResponses = false

    private val pending = mutableMapOf<LocalDate, CompletableDeferred<DataResult<List<Sailing>>>>()

    fun respond(date: LocalDate, result: DataResult<List<Sailing>>) {
        pending.getValue(date).complete(result)
    }

    override suspend fun getRoutes(): DataResult<List<Route>> = DataResult.Success(emptyList())

    override suspend fun getSailings(date: LocalDate): DataResult<SailingsSnapshot> {
        requestedDates += date
        val result = if (holdResponses) {
            CompletableDeferred<DataResult<List<Sailing>>>().also { pending[date] = it }.await()
        } else {
            sailingsForDate?.let { DataResult.Success(it(date)) } ?: defaultResult
        }
        return result.map { SailingsSnapshot(it, cachedAt) }
    }

    override suspend fun getSailing(date: LocalDate, sailingId: String): DataResult<SailingWithSource?> =
        getSailings(date).map { snapshot ->
            snapshot.sailings.find { it.id == sailingId }?.let { SailingWithSource(it, snapshot.cachedAt) }
        }
}

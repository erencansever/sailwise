package dev.erencansever.sailwise.data.repository

import dev.erencansever.sailwise.data.mapper.toDomain
import dev.erencansever.sailwise.data.mapper.toDomainOrNull
import dev.erencansever.sailwise.data.remote.SailwiseApi
import dev.erencansever.sailwise.data.safeCall
import dev.erencansever.sailwise.di.IoDispatcher
import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Network-only for now; Room-backed offline-first caching is added in Step 5. */
class DefaultSailingsRepository @Inject constructor(
    private val api: SailwiseApi,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SailingsRepository {

    override suspend fun getRoutes(): DataResult<List<Route>> = withContext(ioDispatcher) {
        safeCall { api.getRoutes().map { it.toDomain() } }
    }

    override suspend fun getSailings(date: LocalDate): DataResult<List<Sailing>> = withContext(ioDispatcher) {
        safeCall {
            // Both requests run in parallel; if either fails, the other is cancelled.
            coroutineScope {
                val routes = async { api.getRoutes().map { it.toDomain() } }
                val statuses = async { api.getStatus().sailings.mapNotNull { it.toDomainOrNull() } }
                SailingScheduler.sailingsOn(date, routes.await(), statuses.await())
            }
        }
    }
}

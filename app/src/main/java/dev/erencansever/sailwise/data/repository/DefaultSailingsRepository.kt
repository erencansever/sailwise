package dev.erencansever.sailwise.data.repository

import dev.erencansever.sailwise.data.local.dao.CacheDao
import dev.erencansever.sailwise.data.local.entity.CachedDocumentEntity
import dev.erencansever.sailwise.data.mapper.toDomain
import dev.erencansever.sailwise.data.mapper.toDomainOrNull
import dev.erencansever.sailwise.data.mapper.updatedAtInstant
import dev.erencansever.sailwise.data.remote.SailwiseApi
import dev.erencansever.sailwise.data.remote.dto.RouteDto
import dev.erencansever.sailwise.data.remote.dto.StatusFeedDto
import dev.erencansever.sailwise.data.safeCall
import dev.erencansever.sailwise.di.IoDispatcher
import dev.erencansever.sailwise.domain.model.Route
import dev.erencansever.sailwise.domain.model.SailingsSnapshot
import dev.erencansever.sailwise.domain.repository.SailingWithSource
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.result.map
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Network first, cache as fallback: every successful fetch is stored in Room, and when the network
 * fails the last stored timetable and status are used instead (marked with when they were fetched).
 */
class DefaultSailingsRepository @Inject constructor(
    private val api: SailwiseApi,
    private val cacheDao: CacheDao,
    private val json: Json,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SailingsRepository {

    override suspend fun getRoutes(): DataResult<List<Route>> = withContext(ioDispatcher) {
        safeCall { api.getRoutes().map { it.toDomain() } }
    }

    override suspend fun getSailings(date: LocalDate): DataResult<SailingsSnapshot> = withContext(ioDispatcher) {
        val fresh = safeCall {
            // Both requests run in parallel; if either fails, the other is cancelled.
            coroutineScope {
                val routes = async { api.getRoutes() }
                val status = async { api.getStatus() }
                ApiDocuments(routes.await(), status.await())
            }
        }
        when (fresh) {
            is DataResult.Success -> {
                val snapshot = safeCall { fresh.data.toSnapshot(date, cachedAt = null) }
                // Only cache data the app can actually use.
                if (snapshot is DataResult.Success) safeCall { save(fresh.data) }
                snapshot
            }
            is DataResult.Failure -> {
                val cached = safeCall { load() }
                if (cached is DataResult.Success && cached.data != null) {
                    safeCall { cached.data.documents.toSnapshot(date, cachedAt = cached.data.fetchedAt) }
                } else {
                    fresh
                }
            }
        }
    }

    override suspend fun getSailing(date: LocalDate, sailingId: String): DataResult<SailingWithSource?> =
        getSailings(date).map { snapshot ->
            snapshot.sailings.find { it.id == sailingId }?.let { SailingWithSource(it, snapshot.cachedAt) }
        }

    private data class ApiDocuments(val routes: List<RouteDto>, val status: StatusFeedDto)

    private data class CachedDocuments(val documents: ApiDocuments, val fetchedAt: Instant)

    private fun ApiDocuments.toSnapshot(date: LocalDate, cachedAt: Instant?) = SailingsSnapshot(
        sailings = SailingScheduler.sailingsOn(
            date = date,
            routes = routes.map { it.toDomain() },
            statusUpdates = status.sailings.mapNotNull { it.toDomainOrNull() },
            statusUpdatedAt = status.updatedAtInstant(),
        ),
        cachedAt = cachedAt,
    )

    private suspend fun save(documents: ApiDocuments) {
        val now = clock.millis()
        cacheDao.upsert(
            CachedDocumentEntity(KEY_ROUTES, json.encodeToString(documents.routes), now),
            CachedDocumentEntity(KEY_STATUS, json.encodeToString(documents.status), now),
        )
    }

    private suspend fun load(): CachedDocuments? {
        val routes = cacheDao.get(KEY_ROUTES) ?: return null
        val status = cacheDao.get(KEY_STATUS) ?: return null
        return CachedDocuments(
            documents = ApiDocuments(
                routes = json.decodeFromString<List<RouteDto>>(routes.body),
                status = json.decodeFromString<StatusFeedDto>(status.body),
            ),
            fetchedAt = Instant.ofEpochMilli(minOf(routes.fetchedAtEpochMillis, status.fetchedAtEpochMillis)),
        )
    }

    private companion object {
        const val KEY_ROUTES = "routes"
        const val KEY_STATUS = "status"
    }
}

package dev.erencansever.sailwise.data

import dev.erencansever.sailwise.data.mapper.toDomain
import dev.erencansever.sailwise.data.mapper.toDomainOrNull
import dev.erencansever.sailwise.data.remote.dto.RouteDto
import dev.erencansever.sailwise.data.remote.dto.StatusFeedDto
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract test: the published mock API files must parse and map with the app's real DTOs and mappers.
 * A broken edit to mock-api/ fails here instead of in the app.
 */
class MockApiContractTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val apiDir = File("../mock-api/v1")

    @Test
    fun `routes json maps to valid domain routes`() {
        val routes = json.decodeFromString<List<RouteDto>>(File(apiDir, "routes.json").readText()).map { it.toDomain() }

        assertTrue(routes.isNotEmpty())
        assertEquals("route ids must be unique", routes.size, routes.map { it.id }.toSet().size)
        routes.forEach { assertTrue("${it.id} has no departures", it.departures.isNotEmpty()) }
    }

    @Test
    fun `every status entry refers to an existing departure`() {
        val routes = json.decodeFromString<List<RouteDto>>(File(apiDir, "routes.json").readText()).map { it.toDomain() }
        val statuses = json.decodeFromString<StatusFeedDto>(File(apiDir, "status.json").readText()).sailings

        val departures = routes.flatMap { route -> route.departures.map { route.id to it.time } }.toSet()
        statuses.forEach { dto ->
            val update = dto.toDomainOrNull()
            assertTrue("unknown status ${dto.status}", update != null)
            assertTrue("no departure for ${dto.routeId} ${dto.departureTime}", update!!.routeId to update.departureTime in departures)
        }
    }
}

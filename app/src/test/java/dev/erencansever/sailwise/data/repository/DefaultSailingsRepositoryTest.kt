package dev.erencansever.sailwise.data.repository

import dev.erencansever.sailwise.data.remote.SailwiseApi
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.domain.result.DataResult
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class DefaultSailingsRepositoryTest {

    private val server = MockWebServer()
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: DefaultSailingsRepository

    private val sunday = LocalDate.of(2026, 12, 20)

    private val routesJson = """
        [{
          "id": "ist-bur",
          "origin": {"code": "TRYNK", "name": "Yenikapı", "city": "Istanbul", "country": "TR", "time_zone": "Europe/Istanbul"},
          "destination": {"code": "TRGZY", "name": "Güzelyalı", "city": "Bursa", "country": "TR", "time_zone": "Europe/Istanbul"},
          "duration_minutes": 105,
          "vessel": "MV Marmara Star",
          "departures": [{"time": "07:30", "days": [7]}, {"time": "18:30", "days": [7]}],
          "some_future_field": true
        }]
    """.trimIndent()

    private val statusJson = """
        {"updated_at": "2026-12-20T09:00:00Z", "sailings": [
          {"route_id": "ist-bur", "departure_time": "18:30", "status": "DELAYED", "delay_minutes": 25}
        ]}
    """.trimIndent()

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/v1/"))
            .client(OkHttpClient())
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(SailwiseApi::class.java)
        repository = DefaultSailingsRepository(api, dispatcher)
    }

    @After
    fun tearDown() {
        server.close()
    }

    /** Answers by path, because the two requests in getSailings run in parallel. */
    private fun serve(routes: MockResponse = ok(routesJson), status: MockResponse = ok(statusJson)) {
        server.dispatcher = object : mockwebserver3.Dispatcher() {
            override fun dispatch(request: mockwebserver3.RecordedRequest): MockResponse =
                when (request.url.encodedPath) {
                    "/v1/routes.json" -> routes
                    "/v1/status.json" -> status
                    else -> MockResponse.Builder().code(404).build()
                }
        }
    }

    private fun ok(body: String) = MockResponse.Builder().code(200).body(body).build()

    @Test
    fun `getSailings combines timetable and status feed`() = runTest(dispatcher) {
        serve()

        val result = repository.getSailings(sunday)

        assertTrue(result is DataResult.Success)
        val sailings = (result as DataResult.Success).data
        assertEquals(2, sailings.size)
        assertEquals(SailingStatus.OnTime, sailings[0].status)
        assertEquals(SailingStatus.Delayed(Duration.ofMinutes(25), null), sailings[1].status)
    }

    @Test
    fun `getSailing finds a sailing by id, or returns null`() = runTest(dispatcher) {
        serve()

        val found = repository.getSailing(sunday, "ist-bur-20261220-1830")
        val missing = repository.getSailing(sunday, "ist-bur-20261220-2359")

        assertEquals(SailingStatus.Delayed(Duration.ofMinutes(25), null), (found as DataResult.Success).data?.status)
        assertEquals(java.time.Instant.parse("2026-12-20T09:00:00Z"), found.data?.statusUpdatedAt)
        assertEquals(DataResult.Success(null), missing)
    }

    @Test
    fun `http error is reported as Server error with its code`() = runTest(dispatcher) {
        serve(routes = MockResponse.Builder().code(503).build())

        assertEquals(DataResult.Failure(DataError.Server(503)), repository.getRoutes())
    }

    @Test
    fun `malformed json is reported as Parsing error`() = runTest(dispatcher) {
        serve(routes = ok("""[{"id": "missing-fields"}]"""))

        assertEquals(DataResult.Failure(DataError.Parsing), repository.getRoutes())
    }

    @Test
    fun `invalid values are reported as Parsing error`() = runTest(dispatcher) {
        serve(routes = ok(routesJson.replace("Europe/Istanbul", "Mars/Olympus")))

        assertEquals(DataResult.Failure(DataError.Parsing), repository.getSailings(sunday))
    }

    @Test
    fun `unreachable server is reported as Network error`() = runTest(dispatcher) {
        // Closing the server makes the connection fail before any HTTP response exists.
        // (A SocketEffect combined with a custom Dispatcher is applied too late and yields an empty 200.)
        server.close()

        assertEquals(DataResult.Failure(DataError.Network), repository.getRoutes())
    }

    @Test
    fun `empty 200 response is reported as Parsing error`() = runTest(dispatcher) {
        serve(routes = ok(""))

        assertEquals(DataResult.Failure(DataError.Parsing), repository.getRoutes())
    }

    @Test
    fun `a failing status feed fails the whole sailings request`() = runTest(dispatcher) {
        serve(status = MockResponse.Builder().code(500).build())

        assertEquals(DataResult.Failure(DataError.Server(500)), repository.getSailings(sunday))
    }
}

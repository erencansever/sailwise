package dev.erencansever.sailwise.ui.sailings

import app.cash.turbine.test
import dev.erencansever.sailwise.domain.model.Departure
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.FakeSailingsRepository
import dev.erencansever.sailwise.testing.MainDispatcherRule
import dev.erencansever.sailwise.testing.TestData
import dev.erencansever.sailwise.testing.keepSubscribed
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SailingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.of("Europe/Istanbul")
    private val clock = Clock.fixed(Instant.parse("2026-12-20T07:00:00Z"), zone) // Sunday 10:00 in Istanbul
    private val today = LocalDate.of(2026, 12, 20)
    private val repository = FakeSailingsRepository()

    private val bursa = TestData.route(id = "ist-bur")
    private val dover = TestData.route(id = "dov-cal", zone = "Europe/London").copy(
        origin = TestData.dover,
        destination = TestData.calais,
        departures = listOf(Departure(LocalTime.of(10, 0), DayOfWeek.entries.toSet())),
    )

    private fun sailings(date: LocalDate = today, cancelDover: Boolean = false): List<Sailing> =
        SailingScheduler.sailingsOn(date, listOf(bursa, dover), emptyList()).map {
            if (cancelDover && it.route.id == "dov-cal") it.copy(status = SailingStatus.Cancelled(null)) else it
        }

    private fun createViewModel() = SailingsViewModel(repository, clock)

    private fun kotlinx.coroutines.test.TestScope.keepSubscribed(viewModel: SailingsViewModel) =
        keepSubscribed(viewModel.uiState)

    @Test
    fun `shows loading, then today's sailings`() = runTest {
        repository.holdResponses = true
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(SailingsListState.Loading, awaitItem().list)
            repository.respond(today, DataResult.Success(sailings()))
            assertEquals(SailingsListState.Content(sailings()), awaitItem().list)
        }
        assertEquals(listOf(today), repository.requestedDates)
    }

    @Test
    fun `offers seven dates starting today`() = runTest {
        val state = createViewModel().uiState.value

        assertEquals(today, state.today)
        assertEquals((0L until 7L).map(today::plusDays), state.dates)
        assertEquals(today, state.selectedDate)
    }

    @Test
    fun `a day without sailings shows NoSailings`() = runTest {
        repository.defaultResult = DataResult.Success(emptyList())
        val viewModel = createViewModel()
        keepSubscribed(viewModel)

        assertEquals(SailingsListState.NoSailings, viewModel.uiState.value.list)
    }

    @Test
    fun `initial failure shows a blocking error, and retry recovers`() = runTest {
        repository.defaultResult = DataResult.Failure(DataError.Network)
        val viewModel = createViewModel()
        keepSubscribed(viewModel)
        assertEquals(SailingsListState.Error(DataError.Network), viewModel.uiState.value.list)

        repository.defaultResult = DataResult.Success(sailings())
        viewModel.onEvent(SailingsEvent.Retry)

        assertEquals(SailingsListState.Content(sailings()), viewModel.uiState.value.list)
    }

    @Test
    fun `failed refresh keeps showing data and reports a one-off error`() = runTest {
        repository.defaultResult = DataResult.Success(sailings())
        val viewModel = createViewModel()
        keepSubscribed(viewModel)

        repository.defaultResult = DataResult.Failure(DataError.Server(503))
        viewModel.onEvent(SailingsEvent.Refresh)

        val state = viewModel.uiState.value
        assertEquals(SailingsListState.Content(sailings()), state.list)
        assertEquals(DataError.Server(503), state.transientError)
        assertEquals(false, state.isRefreshing)

        viewModel.onEvent(SailingsEvent.TransientErrorShown)
        assertNull(viewModel.uiState.value.transientError)
    }

    @Test
    fun `selecting a date loads that date`() = runTest {
        val tomorrow = today.plusDays(1)
        repository.defaultResult = DataResult.Success(sailings())
        val viewModel = createViewModel()
        keepSubscribed(viewModel)

        viewModel.onEvent(SailingsEvent.DateSelected(tomorrow))

        assertEquals(tomorrow, viewModel.uiState.value.selectedDate)
        assertEquals(listOf(today, tomorrow), repository.requestedDates)
    }

    @Test
    fun `a slow response for an old date never overwrites the newly selected date`() = runTest {
        val tomorrow = today.plusDays(1)
        repository.holdResponses = true
        val viewModel = createViewModel()
        keepSubscribed(viewModel)

        viewModel.onEvent(SailingsEvent.DateSelected(tomorrow))
        repository.respond(today, DataResult.Success(sailings(today))) // arrives late, must be ignored
        assertEquals(SailingsListState.Loading, viewModel.uiState.value.list)

        repository.respond(tomorrow, DataResult.Success(sailings(tomorrow)))
        assertEquals(SailingsListState.Content(sailings(tomorrow)), viewModel.uiState.value.list)
    }

    @Test
    fun `search and hide-cancelled filter the list without reloading`() = runTest {
        repository.defaultResult = DataResult.Success(sailings(cancelDover = true))
        val viewModel = createViewModel()
        keepSubscribed(viewModel)

        viewModel.onEvent(SailingsEvent.QueryChanged("dover"))
        assertEquals(listOf("dov-cal"), (viewModel.uiState.value.list as SailingsListState.Content).sailings.map { it.route.id })

        viewModel.onEvent(SailingsEvent.HideCancelledChanged(true))
        assertEquals(SailingsListState.NoMatches, viewModel.uiState.value.list)

        viewModel.onEvent(SailingsEvent.QueryChanged(""))
        assertEquals(listOf("ist-bur"), (viewModel.uiState.value.list as SailingsListState.Content).sailings.map { it.route.id })
        assertEquals(1, repository.requestedDates.size)
    }

    @Test
    fun `cached data shows when it was fetched`() = runTest {
        val fetchedAt = Instant.parse("2026-12-20T06:30:00Z")
        repository.defaultResult = DataResult.Success(sailings())
        repository.cachedAt = fetchedAt
        val viewModel = createViewModel()
        keepSubscribed(viewModel)

        assertEquals(fetchedAt, viewModel.uiState.value.offlineDataFrom)

        repository.cachedAt = null
        viewModel.onEvent(SailingsEvent.Refresh)
        assertNull(viewModel.uiState.value.offlineDataFrom)
    }
}

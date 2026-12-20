package dev.erencansever.sailwise.ui.trips

import dev.erencansever.sailwise.domain.model.Departure
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.FakeSailingsRepository
import dev.erencansever.sailwise.testing.FakeTripsRepository
import dev.erencansever.sailwise.testing.MainDispatcherRule
import dev.erencansever.sailwise.testing.TestData
import dev.erencansever.sailwise.testing.keepSubscribed
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TripsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 20)
    private val clock = Clock.fixed(Instant.parse("2026-12-20T07:00:00Z"), ZoneId.of("UTC")) // 10:00 in Istanbul
    private val route = TestData.route(
        departures = listOf(
            Departure(LocalTime.of(7, 30), DayOfWeek.entries.toSet()),
            Departure(LocalTime.of(18, 30), DayOfWeek.entries.toSet()),
        ),
    )
    private val sailingsToday = SailingScheduler.sailingsOn(today, listOf(route), emptyList())
    private val morning = sailingsToday[0] // already arrived
    private val evening = sailingsToday[1] // upcoming
    private val tomorrow = SailingScheduler.sailingsOn(today.plusDays(1), listOf(route), emptyList())[0]

    private val tripsRepository = FakeTripsRepository()
    private val sailingsRepository = FakeSailingsRepository()

    private fun createViewModel() = TripsViewModel(tripsRepository, sailingsRepository, clock)

    @Test
    fun `no trips shows the empty state`() = runTest {
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        assertTrue(viewModel.uiState.value.isEmpty)
    }

    @Test
    fun `trips are split into upcoming (soonest first) and past`() = runTest {
        tripsRepository.bookTrip(tomorrow, "A")
        tripsRepository.bookTrip(morning, "B")
        tripsRepository.bookTrip(evening, "C")
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        val state = viewModel.uiState.value
        assertEquals(listOf(evening.id, tomorrow.id), state.upcoming.map { it.trip.sailingId })
        assertEquals(listOf(morning.id), state.past.map { it.trip.sailingId })
    }

    @Test
    fun `upcoming trips show the live status`() = runTest {
        val delayed = SailingStatus.Delayed(Duration.ofMinutes(25), "Wind")
        sailingsRepository.defaultResult = DataResult.Success(listOf(morning, evening.copy(status = delayed)))
        tripsRepository.bookTrip(evening, "Eren")
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        assertEquals(delayed, viewModel.uiState.value.upcoming.single().status)
        assertEquals(listOf(today), sailingsRepository.requestedDates) // past trips need no status
    }

    @Test
    fun `delete can be undone`() = runTest {
        val trip = tripsRepository.bookTrip(evening, "Eren")
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        viewModel.onEvent(TripsEvent.Delete(trip))
        assertTrue(viewModel.uiState.value.upcoming.isEmpty())
        assertEquals(trip, viewModel.uiState.value.recentlyDeleted)

        viewModel.onEvent(TripsEvent.UndoDelete)
        assertEquals(listOf(trip), viewModel.uiState.value.upcoming.map { it.trip })
        assertNull(viewModel.uiState.value.recentlyDeleted)
    }

    @Test
    fun `dismissed undo message forgets the deleted trip`() = runTest {
        val trip = tripsRepository.bookTrip(evening, "Eren")
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        viewModel.onEvent(TripsEvent.Delete(trip))
        viewModel.onEvent(TripsEvent.DeleteMessageShown)
        viewModel.onEvent(TripsEvent.UndoDelete) // too late: nothing to restore

        assertTrue(viewModel.uiState.value.isEmpty)
    }
}

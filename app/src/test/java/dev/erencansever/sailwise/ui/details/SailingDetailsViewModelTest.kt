package dev.erencansever.sailwise.ui.details

import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.FakeSailingsRepository
import dev.erencansever.sailwise.testing.FakeTripsRepository
import dev.erencansever.sailwise.testing.MainDispatcherRule
import dev.erencansever.sailwise.testing.TestData
import dev.erencansever.sailwise.testing.keepSubscribed
import dev.erencansever.sailwise.ui.navigation.SailingDetailsRoute
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SailingDetailsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val date = LocalDate.of(2026, 12, 20)
    private val sailing = SailingScheduler.sailingsOn(date, listOf(TestData.route()), emptyList()).single() // 07:30 Istanbul
    private val beforeDeparture = Clock.fixed(Instant.parse("2026-12-20T03:00:00Z"), ZoneId.of("UTC")) // 06:00 Istanbul
    private val sailingsRepository = FakeSailingsRepository()
    private val tripsRepository = FakeTripsRepository()

    private fun createViewModel(sailingId: String = sailing.id, clock: Clock = beforeDeparture) = SailingDetailsViewModel(
        route = SailingDetailsRoute(sailingId, date.toEpochDay()),
        sailingsRepository = sailingsRepository,
        tripsRepository = tripsRepository,
        clock = clock,
    )

    private fun SailingDetailsViewModel.content() = uiState.value as SailingDetailsUiState.Content

    @Test
    fun `loads the sailing from the navigation arguments`() = runTest {
        sailingsRepository.defaultResult = DataResult.Success(listOf(sailing))
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        assertEquals(sailing, viewModel.content().sailing)
        assertTrue(viewModel.content().canBook)
        assertEquals(listOf(date), sailingsRepository.requestedDates)
    }

    @Test
    fun `unknown sailing id shows NotFound`() = runTest {
        sailingsRepository.defaultResult = DataResult.Success(listOf(sailing))
        val viewModel = createViewModel(sailingId = "gone")
        keepSubscribed(viewModel.uiState)

        assertEquals(SailingDetailsUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `failure shows an error, and retry recovers`() = runTest {
        sailingsRepository.defaultResult = DataResult.Failure(DataError.Network)
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)
        assertEquals(SailingDetailsUiState.Error(DataError.Network), viewModel.uiState.value)

        sailingsRepository.defaultResult = DataResult.Success(listOf(sailing))
        viewModel.retry()

        assertEquals(sailing, viewModel.content().sailing)
    }

    @Test
    fun `booking saves the trip and the screen shows it`() = runTest {
        sailingsRepository.defaultResult = DataResult.Success(listOf(sailing))
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        viewModel.book("  Eren Cansever ")

        val trip = viewModel.content().trip
        assertEquals("Eren Cansever", trip?.passengerName)
        assertEquals(sailing.id, trip?.sailingId)
        assertFalse("cannot book the same sailing twice", viewModel.content().canBook)
    }

    @Test
    fun `cancelled or departed sailings cannot be booked`() = runTest {
        sailingsRepository.defaultResult = DataResult.Success(listOf(sailing.copy(status = SailingStatus.Cancelled(null))))
        val cancelled = createViewModel()
        keepSubscribed(cancelled.uiState)
        assertFalse(cancelled.content().canBook)

        sailingsRepository.defaultResult = DataResult.Success(listOf(sailing))
        val afterDeparture = Clock.fixed(Instant.parse("2026-12-20T05:00:00Z"), ZoneId.of("UTC")) // 08:00 Istanbul
        val departed = createViewModel(clock = afterDeparture)
        keepSubscribed(departed.uiState)
        assertFalse(departed.content().canBook)

        departed.book("Eren")
        assertTrue(tripsRepository.trips.value.isEmpty())
    }

    @Test
    fun `blank passenger name is ignored`() = runTest {
        sailingsRepository.defaultResult = DataResult.Success(listOf(sailing))
        val viewModel = createViewModel()
        keepSubscribed(viewModel.uiState)

        viewModel.book("   ")

        assertTrue(tripsRepository.trips.value.isEmpty())
    }
}

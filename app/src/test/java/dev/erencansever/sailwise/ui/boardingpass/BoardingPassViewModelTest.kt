package dev.erencansever.sailwise.ui.boardingpass

import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.FakeTripsRepository
import dev.erencansever.sailwise.testing.MainDispatcherRule
import dev.erencansever.sailwise.testing.TestData
import dev.erencansever.sailwise.testing.keepSubscribed
import dev.erencansever.sailwise.ui.navigation.BoardingPassRoute
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BoardingPassViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeTripsRepository()
    private val sailing = SailingScheduler.sailingsOn(LocalDate.of(2026, 12, 21), listOf(TestData.route()), emptyList()).single()

    @Test
    fun `shows the saved trip, and NotFound once it is deleted`() = runTest {
        val trip = repository.bookTrip(sailing, "Eren")
        val viewModel = BoardingPassViewModel(BoardingPassRoute(trip.bookingReference), repository)
        keepSubscribed(viewModel.uiState)
        assertEquals(BoardingPassUiState.Content(trip), viewModel.uiState.value)

        repository.deleteTrip(trip.bookingReference)

        assertEquals(BoardingPassUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `QR payload identifies the booking and is versioned`() = runTest {
        val trip = repository.bookTrip(sailing, "Eren Cansever")

        assertEquals("SAILWISE|1|${trip.bookingReference}|${sailing.id}|Eren Cansever", trip.boardingPassPayload())
    }
}

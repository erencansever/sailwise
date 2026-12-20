package dev.erencansever.sailwise.ui.details

import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.schedule.SailingScheduler
import dev.erencansever.sailwise.testing.FakeSailingsRepository
import dev.erencansever.sailwise.testing.MainDispatcherRule
import dev.erencansever.sailwise.testing.TestData
import dev.erencansever.sailwise.ui.navigation.SailingDetailsRoute
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SailingDetailsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val date = LocalDate.of(2026, 12, 20)
    private val sailing = SailingScheduler.sailingsOn(date, listOf(TestData.route()), emptyList()).single()
    private val repository = FakeSailingsRepository()

    private fun createViewModel(sailingId: String = sailing.id) = SailingDetailsViewModel(
        route = SailingDetailsRoute(sailingId, date.toEpochDay()),
        repository = repository,
    )

    @Test
    fun `loads the sailing from the navigation arguments`() = runTest {
        repository.defaultResult = DataResult.Success(listOf(sailing))

        val viewModel = createViewModel()

        assertEquals(SailingDetailsUiState.Content(sailing), viewModel.uiState.value)
        assertEquals(listOf(date), repository.requestedDates)
    }

    @Test
    fun `unknown sailing id shows NotFound`() = runTest {
        repository.defaultResult = DataResult.Success(listOf(sailing))

        assertEquals(SailingDetailsUiState.NotFound, createViewModel(sailingId = "gone").uiState.value)
    }

    @Test
    fun `failure shows an error, and retry recovers`() = runTest {
        repository.defaultResult = DataResult.Failure(DataError.Network)
        val viewModel = createViewModel()
        assertEquals(SailingDetailsUiState.Error(DataError.Network), viewModel.uiState.value)

        repository.defaultResult = DataResult.Success(listOf(sailing))
        viewModel.retry()

        assertEquals(SailingDetailsUiState.Content(sailing), viewModel.uiState.value)
    }
}

package dev.erencansever.sailwise.ui.trips

import org.junit.Assert.assertEquals
import org.junit.Test

class TripsViewModelTest {
    @Test
    fun `initial state is Empty until a data source is connected`() {
        val viewModel = TripsViewModel()
        assertEquals(TripsUiState.Empty, viewModel.uiState.value)
    }
}

package dev.erencansever.sailwise.ui.sailings

import org.junit.Assert.assertEquals
import org.junit.Test

class SailingsViewModelTest {
    @Test
    fun `initial state is Empty until a data source is connected`() {
        val viewModel = SailingsViewModel()
        assertEquals(SailingsUiState.Empty, viewModel.uiState.value)
    }
}

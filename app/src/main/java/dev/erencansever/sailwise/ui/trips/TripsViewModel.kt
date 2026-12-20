package dev.erencansever.sailwise.ui.trips

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class TripsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow<TripsUiState>(TripsUiState.Empty)

    /** Single source of truth for the screen; only the ViewModel can change it. */
    val uiState: StateFlow<TripsUiState> = _uiState.asStateFlow()
}

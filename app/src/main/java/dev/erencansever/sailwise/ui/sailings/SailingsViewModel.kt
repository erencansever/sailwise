package dev.erencansever.sailwise.ui.sailings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class SailingsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow<SailingsUiState>(SailingsUiState.Empty)

    /** Single source of truth for the screen; only the ViewModel can change it. */
    val uiState: StateFlow<SailingsUiState> = _uiState.asStateFlow()
}

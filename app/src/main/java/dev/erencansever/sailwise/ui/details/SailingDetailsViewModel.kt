package dev.erencansever.sailwise.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.ui.navigation.SailingDetailsRoute
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The type-safe route is decoded in the NavHost and passed in with Hilt assisted injection.
 * Compared to reading SavedStateHandle.toRoute() here, the ViewModel has no Android dependency
 * and is unit-tested without Robolectric.
 */
@HiltViewModel(assistedFactory = SailingDetailsViewModel.Factory::class)
class SailingDetailsViewModel @AssistedInject constructor(
    @Assisted private val route: SailingDetailsRoute,
    private val repository: SailingsRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: SailingDetailsRoute): SailingDetailsViewModel
    }

    private val _uiState = MutableStateFlow<SailingDetailsUiState>(SailingDetailsUiState.Loading)
    val uiState: StateFlow<SailingDetailsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = SailingDetailsUiState.Loading
            val date = LocalDate.ofEpochDay(route.epochDay)
            _uiState.value = when (val result = repository.getSailing(date, route.sailingId)) {
                is DataResult.Success -> result.data
                    ?.let { SailingDetailsUiState.Content(it) }
                    ?: SailingDetailsUiState.NotFound
                is DataResult.Failure -> SailingDetailsUiState.Error(result.error)
            }
        }
    }
}

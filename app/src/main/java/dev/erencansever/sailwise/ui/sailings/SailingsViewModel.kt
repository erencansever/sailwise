package dev.erencansever.sailwise.ui.sailings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.domain.search.SailingSearch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SailingsViewModel @Inject constructor(
    private val repository: SailingsRepository,
    clock: Clock,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now(clock)
    private val dates: List<LocalDate> = (0L until DAYS_AHEAD).map(today::plusDays)

    /** Internal source of truth; [uiState] is derived from it, so filtering never goes out of sync. */
    private data class State(
        val selectedDate: LocalDate,
        val query: String = "",
        val hideCancelled: Boolean = false,
        val sailings: List<Sailing>? = null, // null = nothing loaded for selectedDate yet
        val cachedAt: Instant? = null,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val error: DataError? = null,
        val transientError: DataError? = null,
    )

    private val state = MutableStateFlow(State(selectedDate = today))
    private var loadJob: Job? = null

    val uiState: StateFlow<SailingsUiState> = state
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), state.value.toUiState())

    init {
        load(isRefresh = false)
    }

    fun onEvent(event: SailingsEvent) {
        when (event) {
            is SailingsEvent.DateSelected -> if (event.date != state.value.selectedDate) {
                state.update { it.copy(selectedDate = event.date, sailings = null) }
                load(isRefresh = false)
            }
            is SailingsEvent.QueryChanged -> state.update { it.copy(query = event.query) }
            is SailingsEvent.HideCancelledChanged -> state.update { it.copy(hideCancelled = event.hide) }
            SailingsEvent.Refresh -> load(isRefresh = true)
            SailingsEvent.Retry -> load(isRefresh = false)
            SailingsEvent.TransientErrorShown -> state.update { it.copy(transientError = null) }
        }
    }

    private fun load(isRefresh: Boolean) {
        // The newest request always wins: switching dates quickly must never show an older date's result.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            state.update {
                if (isRefresh) it.copy(isRefreshing = true) else it.copy(isLoading = true, error = null)
            }
            val result = repository.getSailings(state.value.selectedDate)
            state.update { current ->
                val idle = current.copy(isLoading = false, isRefreshing = false)
                when (result) {
                    is DataResult.Success ->
                        idle.copy(sailings = result.data.sailings, cachedAt = result.data.cachedAt, error = null)
                    // Keep showing older data if we have it; only block the screen when there is nothing to show.
                    is DataResult.Failure ->
                        if (current.sailings != null) idle.copy(transientError = result.error)
                        else idle.copy(error = result.error)
                }
            }
        }
    }

    private fun State.toUiState() = SailingsUiState(
        today = today,
        dates = dates,
        selectedDate = selectedDate,
        query = query,
        hideCancelled = hideCancelled,
        list = when {
            sailings == null && error != null -> SailingsListState.Error(error)
            sailings == null -> SailingsListState.Loading
            sailings.isEmpty() -> SailingsListState.NoSailings
            else -> SailingSearch.filter(sailings, query, hideCancelled)
                .let { if (it.isEmpty()) SailingsListState.NoMatches else SailingsListState.Content(it) }
        },
        isRefreshing = isRefreshing,
        transientError = transientError,
        offlineDataFrom = cachedAt.takeIf { sailings != null },
    )

    private companion object {
        const val DAYS_AHEAD = 7L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

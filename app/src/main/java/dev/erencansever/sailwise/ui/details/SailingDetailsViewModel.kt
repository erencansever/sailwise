package dev.erencansever.sailwise.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.repository.SailingWithSource
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.repository.TripsRepository
import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.domain.result.DataResult
import dev.erencansever.sailwise.ui.navigation.SailingDetailsRoute
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The type-safe route is decoded in the NavHost and passed in with Hilt assisted injection.
 * Compared to reading SavedStateHandle.toRoute() here, the ViewModel has no Android dependency
 * and is unit-tested without Robolectric.
 */
@HiltViewModel(assistedFactory = SailingDetailsViewModel.Factory::class)
class SailingDetailsViewModel @AssistedInject constructor(
    @Assisted private val route: SailingDetailsRoute,
    private val sailingsRepository: SailingsRepository,
    private val tripsRepository: TripsRepository,
    private val clock: Clock,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: SailingDetailsRoute): SailingDetailsViewModel
    }

    private sealed interface Load {
        data object Loading : Load
        data class Loaded(val result: SailingWithSource?) : Load
        data class Failed(val error: DataError) : Load
    }

    private val load = MutableStateFlow<Load>(Load.Loading)
    private var loadJob: Job? = null

    /** Remote sailing + local trip: booking updates the screen through Room, with no manual refresh. */
    val uiState: StateFlow<SailingDetailsUiState> =
        combine(load, tripsRepository.observeTripForSailing(route.sailingId)) { load, trip ->
            when (load) {
                Load.Loading -> SailingDetailsUiState.Loading
                is Load.Failed -> SailingDetailsUiState.Error(load.error)
                is Load.Loaded -> load.result?.let { (sailing, cachedAt) ->
                    SailingDetailsUiState.Content(
                        sailing = sailing,
                        cachedAt = cachedAt,
                        trip = trip,
                        canBook = trip == null &&
                            sailing.status !is SailingStatus.Cancelled &&
                            sailing.expectedDeparture.toInstant().isAfter(clock.instant()),
                    )
                } ?: SailingDetailsUiState.NotFound
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SailingDetailsUiState.Loading)

    init {
        load()
    }

    fun retry() = load()

    /** Saves the trip; the screen updates when Room emits it. Blank names are ignored (the dialog prevents them). */
    fun book(passengerName: String) {
        val content = uiState.value as? SailingDetailsUiState.Content ?: return
        if (!content.canBook || passengerName.isBlank()) return
        viewModelScope.launch { tripsRepository.bookTrip(content.sailing, passengerName) }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            load.value = Load.Loading
            val date = LocalDate.ofEpochDay(route.epochDay)
            load.value = when (val result = sailingsRepository.getSailing(date, route.sailingId)) {
                is DataResult.Success -> Load.Loaded(result.data)
                is DataResult.Failure -> Load.Failed(result.error)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

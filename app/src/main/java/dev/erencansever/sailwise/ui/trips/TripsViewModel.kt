package dev.erencansever.sailwise.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.domain.repository.SailingsRepository
import dev.erencansever.sailwise.domain.repository.TripsRepository
import dev.erencansever.sailwise.domain.result.DataResult
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class TripsViewModel @Inject constructor(
    private val tripsRepository: TripsRepository,
    private val sailingsRepository: SailingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val statuses = MutableStateFlow<Map<String, SailingStatus>>(emptyMap())
    private val recentlyDeleted = MutableStateFlow<Trip?>(null)

    val uiState: StateFlow<TripsUiState> =
        combine(tripsRepository.observeTrips(), statuses, recentlyDeleted) { trips, statuses, deleted ->
            val now = clock.instant()
            val (upcoming, past) = trips.partition { it.arrival.toInstant().isAfter(now) }
            TripsUiState(
                isLoading = false,
                upcoming = upcoming.sortedBy { it.departure.toInstant() }.map { TripItem(it, statuses[it.sailingId]) },
                past = past.sortedByDescending { it.departure.toInstant() }.map { TripItem(it, null) },
                recentlyDeleted = deleted,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TripsUiState())

    init {
        // Whenever the set of upcoming travel dates changes, fetch live statuses for them (cache fallback included).
        viewModelScope.launch {
            tripsRepository.observeTrips()
                .map { trips ->
                    val now = clock.instant()
                    trips.filter { it.arrival.toInstant().isAfter(now) }.map { it.departure.toLocalDate() }.toSortedSet()
                }
                .distinctUntilChanged()
                .collectLatest { dates ->
                    dates.forEach { date ->
                        val result = sailingsRepository.getSailings(date)
                        if (result is DataResult.Success) {
                            statuses.update { current -> current + result.data.sailings.associate { it.id to it.status } }
                        }
                    }
                }
        }
    }

    fun onEvent(event: TripsEvent) {
        when (event) {
            is TripsEvent.Delete -> viewModelScope.launch {
                tripsRepository.deleteTrip(event.trip.bookingReference)
                recentlyDeleted.value = event.trip
            }
            TripsEvent.UndoDelete -> recentlyDeleted.value?.let { trip ->
                recentlyDeleted.value = null
                viewModelScope.launch { tripsRepository.restoreTrip(trip) }
            }
            TripsEvent.DeleteMessageShown -> recentlyDeleted.value = null
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

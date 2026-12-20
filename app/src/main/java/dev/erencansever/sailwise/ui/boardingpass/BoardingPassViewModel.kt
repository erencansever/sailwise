package dev.erencansever.sailwise.ui.boardingpass

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.domain.repository.TripsRepository
import dev.erencansever.sailwise.ui.navigation.BoardingPassRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface BoardingPassUiState {
    data object Loading : BoardingPassUiState
    data class Content(val trip: Trip) : BoardingPassUiState
    data object NotFound : BoardingPassUiState
}

/** Reads only from Room: the boarding pass never needs the network. */
@HiltViewModel(assistedFactory = BoardingPassViewModel.Factory::class)
class BoardingPassViewModel @AssistedInject constructor(
    @Assisted route: BoardingPassRoute,
    tripsRepository: TripsRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: BoardingPassRoute): BoardingPassViewModel
    }

    val uiState: StateFlow<BoardingPassUiState> = tripsRepository.observeTrip(route.bookingReference)
        .map { trip -> trip?.let { BoardingPassUiState.Content(it) } ?: BoardingPassUiState.NotFound }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BoardingPassUiState.Loading)
}

/** What the QR code encodes. A real operator would sign this; here it identifies the booking. */
fun Trip.boardingPassPayload(): String = "SAILWISE|1|$bookingReference|$sailingId|$passengerName"

package dev.erencansever.sailwise.ui.trips

/**
 * Everything the Trips screen can show. The screen renders exactly one of these states,
 * so impossible combinations (e.g. loading *and* error) cannot be represented.
 * A `Content` state is added once the data layer exists.
 */
sealed interface TripsUiState {
    data object Loading : TripsUiState
    data object Empty : TripsUiState
}

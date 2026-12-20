package dev.erencansever.sailwise.ui.trips

import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.domain.model.Trip

data class TripsUiState(
    val isLoading: Boolean = true,
    val upcoming: List<TripItem> = emptyList(),
    val past: List<TripItem> = emptyList(),
    /** A trip that was just deleted and can still be restored (undo snackbar). */
    val recentlyDeleted: Trip? = null,
) {
    val isEmpty: Boolean get() = !isLoading && upcoming.isEmpty() && past.isEmpty()
}

/** A saved trip with its live status, if the status feed (or its cache) knows it. */
data class TripItem(
    val trip: Trip,
    val status: SailingStatus?,
)

sealed interface TripsEvent {
    data class Delete(val trip: Trip) : TripsEvent
    data object UndoDelete : TripsEvent
    data object DeleteMessageShown : TripsEvent
}

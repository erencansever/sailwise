package dev.erencansever.sailwise.ui.sailings

import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.result.DataError
import java.time.Instant
import java.time.LocalDate

/** Everything the Sailings screen renders. Immutable; produced only by [SailingsViewModel]. */
data class SailingsUiState(
    val today: LocalDate,
    val dates: List<LocalDate>,
    val selectedDate: LocalDate,
    val query: String,
    val hideCancelled: Boolean,
    val list: SailingsListState,
    val isRefreshing: Boolean,
    /** A refresh failed while older data is still on screen: shown once as a snackbar, then cleared. */
    val transientError: DataError?,
    /** Set when the network failed and cached data is shown: when that data was fetched. */
    val offlineDataFrom: Instant? = null,
)

/** The list area shows exactly one of these. */
sealed interface SailingsListState {
    data object Loading : SailingsListState
    data class Content(val sailings: List<Sailing>) : SailingsListState

    /** No sailings run on the selected date. */
    data object NoSailings : SailingsListState

    /** Sailings exist, but none match the search or filters. */
    data object NoMatches : SailingsListState
    data class Error(val error: DataError) : SailingsListState
}

/** User intents (MVI): the screen only reports what happened; the ViewModel decides what changes. */
sealed interface SailingsEvent {
    data class DateSelected(val date: LocalDate) : SailingsEvent
    data class QueryChanged(val query: String) : SailingsEvent
    data class HideCancelledChanged(val hide: Boolean) : SailingsEvent
    data object Refresh : SailingsEvent
    data object Retry : SailingsEvent
    data object TransientErrorShown : SailingsEvent
}

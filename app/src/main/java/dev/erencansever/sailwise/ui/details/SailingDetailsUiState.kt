package dev.erencansever.sailwise.ui.details

import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.domain.result.DataError
import java.time.Instant

sealed interface SailingDetailsUiState {
    data object Loading : SailingDetailsUiState

    data class Content(
        val sailing: Sailing,
        /** Set when shown from the offline cache. */
        val cachedAt: Instant? = null,
        /** The user's saved trip for this sailing, if any. */
        val trip: Trip? = null,
        /** False for cancelled or departed sailings, or when already saved. */
        val canBook: Boolean = false,
    ) : SailingDetailsUiState

    /** The sailing does not exist for that date, e.g. the timetable changed since the list was loaded. */
    data object NotFound : SailingDetailsUiState
    data class Error(val error: DataError) : SailingDetailsUiState
}

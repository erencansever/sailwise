package dev.erencansever.sailwise.ui.details

import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.result.DataError

sealed interface SailingDetailsUiState {
    data object Loading : SailingDetailsUiState
    data class Content(val sailing: Sailing) : SailingDetailsUiState

    /** The sailing does not exist for that date, e.g. the timetable changed since the list was loaded. */
    data object NotFound : SailingDetailsUiState
    data class Error(val error: DataError) : SailingDetailsUiState
}

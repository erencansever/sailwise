package dev.erencansever.sailwise.ui.sailings

/**
 * Everything the Sailings screen can show. The screen renders exactly one of these states,
 * so impossible combinations (e.g. loading *and* error) cannot be represented.
 * A `Content` state is added once the data layer exists.
 */
sealed interface SailingsUiState {
    data object Loading : SailingsUiState
    data object Empty : SailingsUiState
}

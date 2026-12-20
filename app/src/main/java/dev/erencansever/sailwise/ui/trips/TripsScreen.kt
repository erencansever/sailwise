package dev.erencansever.sailwise.ui.trips

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.erencansever.sailwise.R
import dev.erencansever.sailwise.ui.components.EmptyState
import dev.erencansever.sailwise.ui.components.LoadingState
import dev.erencansever.sailwise.ui.theme.SailwiseTheme

/** Stateful entry point: wires the ViewModel to the stateless content below. */
@Composable
fun TripsScreen(
    modifier: Modifier = Modifier,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TripsContent(uiState = uiState, modifier = modifier)
}

/** Stateless: renders a [TripsUiState]. Easy to preview and to UI-test. */
@Composable
internal fun TripsContent(
    uiState: TripsUiState,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        TripsUiState.Loading -> LoadingState(modifier)
        TripsUiState.Empty -> EmptyState(
            iconRes = R.drawable.ic_trips,
            title = stringResource(R.string.trips_empty_title),
            message = stringResource(R.string.trips_empty_message),
            modifier = modifier,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripsEmptyPreview() {
    SailwiseTheme { TripsContent(uiState = TripsUiState.Empty) }
}

@Preview(showBackground = true)
@Composable
private fun TripsLoadingPreview() {
    SailwiseTheme { TripsContent(uiState = TripsUiState.Loading) }
}

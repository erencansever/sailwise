package dev.erencansever.sailwise.ui.sailings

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
fun SailingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SailingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SailingsContent(uiState = uiState, modifier = modifier)
}

/** Stateless: renders a [SailingsUiState]. Easy to preview and to UI-test. */
@Composable
internal fun SailingsContent(
    uiState: SailingsUiState,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        SailingsUiState.Loading -> LoadingState(modifier)
        SailingsUiState.Empty -> EmptyState(
            iconRes = R.drawable.ic_sailings,
            title = stringResource(R.string.sailings_empty_title),
            message = stringResource(R.string.sailings_empty_message),
            modifier = modifier,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SailingsEmptyPreview() {
    SailwiseTheme { SailingsContent(uiState = SailingsUiState.Empty) }
}

@Preview(showBackground = true)
@Composable
private fun SailingsLoadingPreview() {
    SailwiseTheme { SailingsContent(uiState = SailingsUiState.Loading) }
}

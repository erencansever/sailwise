package dev.erencansever.sailwise.ui.sailings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.erencansever.sailwise.R
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.ui.components.EmptyState
import dev.erencansever.sailwise.ui.components.ErrorState
import dev.erencansever.sailwise.ui.components.LoadingState
import dev.erencansever.sailwise.ui.components.OfflineBanner
import dev.erencansever.sailwise.ui.format.currentLocale
import dev.erencansever.sailwise.ui.format.dateLabel
import dev.erencansever.sailwise.ui.format.errorMessage
import dev.erencansever.sailwise.ui.theme.SailwiseTheme
import java.time.LocalDate

/** Stateful entry point: wires the ViewModel to the stateless content below. */
@Composable
fun SailingsScreen(
    onSailingClick: (Sailing) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SailingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SailingsContent(uiState = uiState, onEvent = viewModel::onEvent, onSailingClick = onSailingClick, modifier = modifier)
}

/** Stateless: renders [SailingsUiState] and reports user intents through [onEvent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SailingsContent(
    uiState: SailingsUiState,
    onEvent: (SailingsEvent) -> Unit,
    modifier: Modifier = Modifier,
    onSailingClick: (Sailing) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val transientMessage = uiState.transientError?.let { stringResource(R.string.refresh_failed, errorMessage(it)) }
    LaunchedEffect(uiState.transientError) {
        if (transientMessage != null) {
            snackbarHostState.showSnackbar(transientMessage)
            onEvent(SailingsEvent.TransientErrorShown)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DateSelector(
                dates = uiState.dates,
                selected = uiState.selectedDate,
                today = uiState.today,
                onSelect = { onEvent(SailingsEvent.DateSelected(it)) },
            )
            SearchAndFilters(uiState = uiState, onEvent = onEvent)
            uiState.offlineDataFrom?.let { OfflineBanner(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }

            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { onEvent(SailingsEvent.Refresh) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when (val list = uiState.list) {
                    SailingsListState.Loading -> LoadingState()
                    is SailingsListState.Content -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(SailingsTestTags.LIST),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(list.sailings, key = { it.id }) { sailing ->
                            SailingCard(sailing, onClick = { onSailingClick(sailing) })
                        }
                    }
                    SailingsListState.NoSailings -> PullableMessage {
                        EmptyState(
                            iconRes = R.drawable.ic_sailings,
                            title = stringResource(R.string.sailings_none_title),
                            message = stringResource(R.string.sailings_none_message),
                        )
                    }
                    SailingsListState.NoMatches -> PullableMessage {
                        EmptyState(
                            iconRes = R.drawable.ic_search,
                            title = stringResource(R.string.sailings_no_matches_title),
                            message = stringResource(
                                if (uiState.hideCancelled) R.string.sailings_no_matches_message_hidden
                                else R.string.sailings_no_matches_message,
                            ),
                        )
                    }
                    is SailingsListState.Error -> PullableMessage {
                        ErrorState(
                            title = stringResource(R.string.error_title),
                            message = errorMessage(list.error),
                            retryLabel = stringResource(R.string.action_retry),
                            onRetry = { onEvent(SailingsEvent.Retry) },
                        )
                    }
                }
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

/** Stable handles for UI tests, independent of texts and layout. */
object SailingsTestTags {
    const val LIST = "sailings_list"
}

/** Pull-to-refresh needs a scrollable child, even for a single centered message. */
@Composable
private fun PullableMessage(content: @Composable () -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { Box(Modifier.fillParentMaxSize()) { content() } }
    }
}

@Composable
private fun DateSelector(
    dates: List<LocalDate>,
    selected: LocalDate,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val locale = currentLocale()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(dates, key = { it.toEpochDay() }) { date ->
            FilterChip(
                selected = date == selected,
                onClick = { onSelect(date) },
                label = { Text(dateLabel(date, today, locale)) },
            )
        }
    }
}

@Composable
private fun SearchAndFilters(uiState: SailingsUiState, onEvent: (SailingsEvent) -> Unit) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = uiState.query,
            onValueChange = { onEvent(SailingsEvent.QueryChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = {
                if (uiState.query.isNotEmpty()) {
                    IconButton(onClick = { onEvent(SailingsEvent.QueryChanged("")) }) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.search_clear))
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = uiState.hideCancelled,
                onClick = { onEvent(SailingsEvent.HideCancelledChanged(!uiState.hideCancelled)) },
                label = { Text(stringResource(R.string.filter_hide_cancelled)) },
            )
            (uiState.list as? SailingsListState.Content)?.let { content ->
                Text(
                    text = pluralStringResource(R.plurals.sailing_count, content.sailings.size, content.sailings.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
    }
}

private fun previewState(list: SailingsListState) = LocalDate.of(2026, 12, 20).let { today ->
    SailingsUiState(
        today = today,
        dates = (0L until 7L).map(today::plusDays),
        selectedDate = today,
        query = "",
        hideCancelled = false,
        list = list,
        isRefreshing = false,
        transientError = null,
    )
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun SailingsContentPreview() {
    SailwiseTheme { SailingsContent(previewState(SailingsListState.Content(SailingsPreviewData.sailings)), onEvent = {}) }
}

@Preview(showBackground = true, heightDp = 500)
@Composable
private fun SailingsErrorPreview() {
    SailwiseTheme { SailingsContent(previewState(SailingsListState.Error(DataError.Network)), onEvent = {}) }
}

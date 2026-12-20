package dev.erencansever.sailwise.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.erencansever.sailwise.R
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.ui.components.EmptyState
import dev.erencansever.sailwise.ui.components.LoadingState
import dev.erencansever.sailwise.ui.format.Formatters
import dev.erencansever.sailwise.ui.format.currentLocale
import dev.erencansever.sailwise.ui.sailings.StatusBadge

@Composable
fun TripsScreen(
    onTripClick: (Trip) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TripsContent(uiState = uiState, onEvent = viewModel::onEvent, onTripClick = onTripClick, modifier = modifier)
}

@Composable
internal fun TripsContent(
    uiState: TripsUiState,
    onEvent: (TripsEvent) -> Unit,
    onTripClick: (Trip) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = uiState.recentlyDeleted?.let { stringResource(R.string.trips_deleted, it.bookingReference) }
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(uiState.recentlyDeleted) {
        if (deletedMessage != null) {
            // Long: an undo action must stay reachable; 4 s (Short) is too brief for many users.
            val result = snackbarHostState.showSnackbar(deletedMessage, undoLabel, duration = SnackbarDuration.Long)
            onEvent(if (result == SnackbarResult.ActionPerformed) TripsEvent.UndoDelete else TripsEvent.DeleteMessageShown)
        }
    }

    Box(modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> LoadingState()
            uiState.isEmpty -> EmptyState(
                iconRes = R.drawable.ic_trips,
                title = stringResource(R.string.trips_empty_title),
                message = stringResource(R.string.trips_empty_message),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                tripSection(R.string.trips_upcoming, uiState.upcoming, onEvent, onTripClick)
                tripSection(R.string.trips_past, uiState.past, onEvent, onTripClick)
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

private fun LazyListScope.tripSection(
    titleRes: Int,
    items: List<TripItem>,
    onEvent: (TripsEvent) -> Unit,
    onTripClick: (Trip) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "header-$titleRes") {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 4.dp)
                .semantics { heading() },
        )
    }
    items(items, key = { it.trip.bookingReference }) { item ->
        SwipeToDeleteTrip(item, onDelete = { onEvent(TripsEvent.Delete(item.trip)) }, onClick = { onTripClick(item.trip) })
    }
}

@Composable
private fun SwipeToDeleteTrip(item: TripItem, onDelete: () -> Unit, onClick: () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) onDelete()
    }
    val deleteLabel = stringResource(R.string.action_delete_trip)
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = MaterialTheme.colorScheme.error)
            }
        },
        // Swiping is not discoverable or accessible on its own: offer the same action to TalkBack users.
        modifier = Modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
        },
    ) {
        TripCard(item, onClick)
    }
}

@Composable
private fun TripCard(item: TripItem, onClick: () -> Unit) {
    val trip = item.trip
    val locale = currentLocale()
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.route_title, trip.origin.city, trip.destination.city),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                item.status?.let { StatusBadge(it) }
            }
            Text(
                text = stringResource(
                    R.string.trips_when,
                    Formatters.shortDate(trip.departure.toLocalDate(), locale),
                    Formatters.time(trip.departure, locale),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = trip.passengerName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(trip.bookingReference, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

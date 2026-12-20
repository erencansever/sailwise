package dev.erencansever.sailwise.ui.details

import android.content.Intent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import dev.erencansever.sailwise.ui.components.OfflineBanner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.erencansever.sailwise.R
import dev.erencansever.sailwise.domain.model.Port
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.model.SailingStatus
import dev.erencansever.sailwise.ui.components.EmptyState
import dev.erencansever.sailwise.ui.components.ErrorState
import dev.erencansever.sailwise.ui.components.LoadingState
import dev.erencansever.sailwise.ui.format.Formatters
import dev.erencansever.sailwise.ui.format.currentLocale
import dev.erencansever.sailwise.ui.format.errorMessage
import dev.erencansever.sailwise.ui.format.formatDuration
import dev.erencansever.sailwise.ui.navigation.SailingDetailsRoute
import dev.erencansever.sailwise.ui.sailings.SailingsPreviewData
import dev.erencansever.sailwise.ui.theme.SailwiseTheme
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

@Composable
fun SailingDetailsScreen(
    route: SailingDetailsRoute,
    onBack: () -> Unit,
    onShowBoardingPass: (bookingReference: String) -> Unit,
    viewModel: SailingDetailsViewModel = hiltViewModel<SailingDetailsViewModel, SailingDetailsViewModel.Factory>(
        creationCallback = { factory -> factory.create(route) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SailingDetailsContent(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::retry,
        onBook = viewModel::book,
        onShowBoardingPass = onShowBoardingPass,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SailingDetailsContent(
    uiState: SailingDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onBook: (passengerName: String) -> Unit = {},
    onShowBoardingPass: (bookingReference: String) -> Unit = {},
) {
    val sailing = (uiState as? SailingDetailsUiState.Content)?.sailing
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        sailing?.let { stringResource(R.string.route_title, it.route.origin.city, it.route.destination.city) }
                            ?: stringResource(R.string.details_title),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = { if (sailing != null) ShareButton(sailing) },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                SailingDetailsUiState.Loading -> LoadingState()
                is SailingDetailsUiState.Content -> SailingDetailsBody(uiState, onBook, onShowBoardingPass)
                SailingDetailsUiState.NotFound -> EmptyState(
                    iconRes = R.drawable.ic_sailings,
                    title = stringResource(R.string.details_not_found_title),
                    message = stringResource(R.string.details_not_found_message),
                )
                is SailingDetailsUiState.Error -> ErrorState(
                    title = stringResource(R.string.details_error_title),
                    message = errorMessage(uiState.error),
                    retryLabel = stringResource(R.string.action_retry),
                    onRetry = onRetry,
                )
            }
        }
    }
}

@Composable
private fun SailingDetailsBody(
    content: SailingDetailsUiState.Content,
    onBook: (String) -> Unit,
    onShowBoardingPass: (String) -> Unit,
    locale: Locale = currentLocale(),
) {
    val sailing = content.sailing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = Formatters.longDate(sailing.scheduledDeparture.toLocalDate(), locale),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content.cachedAt?.let { OfflineBanner(it) }
        StatusCard(sailing, locale)
        TripSection(content, onBook, onShowBoardingPass)
        JourneyCard(sailing, locale)
        InfoCard(sailing, locale)
    }
}

/** "Add to My trips" or, once saved, the booking reference with a link to the boarding pass. */
@Composable
private fun TripSection(
    content: SailingDetailsUiState.Content,
    onBook: (String) -> Unit,
    onShowBoardingPass: (String) -> Unit,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val trip = content.trip
    when {
        trip != null -> OutlinedCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.details_in_trips), style = MaterialTheme.typography.labelLarge)
                    Text(trip.bookingReference, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Button(onClick = { onShowBoardingPass(trip.bookingReference) }) {
                    Text(stringResource(R.string.action_boarding_pass))
                }
            }
        }
        content.canBook -> Button(onClick = { showDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_add_to_trips))
        }
    }
    if (showDialog) {
        PassengerNameDialog(
            onConfirm = { name ->
                showDialog = false
                onBook(name)
            },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun PassengerNameDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val isValid = name.isNotBlank() && name.length <= MAX_NAME_LENGTH
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.book_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= MAX_NAME_LENGTH) name = it },
                    label = { Text(stringResource(R.string.book_dialog_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (isValid) onConfirm(name) }),
                )
                Text(
                    text = stringResource(R.string.book_dialog_demo_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = isValid) { Text(stringResource(R.string.book_dialog_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private const val MAX_NAME_LENGTH = 60

@Composable
private fun StatusCard(sailing: Sailing, locale: Locale) {
    val colors = MaterialTheme.colorScheme
    val status = sailing.status
    val (container, content) = when (status) {
        SailingStatus.OnTime -> colors.secondaryContainer to colors.onSecondaryContainer
        is SailingStatus.Delayed -> colors.tertiaryContainer to colors.onTertiaryContainer
        is SailingStatus.Cancelled -> colors.errorContainer to colors.onErrorContainer
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = when (status) {
                    SailingStatus.OnTime -> stringResource(R.string.details_status_on_time)
                    is SailingStatus.Delayed -> stringResource(R.string.details_status_delayed, status.delay.toMinutes())
                    is SailingStatus.Cancelled -> stringResource(R.string.details_status_cancelled)
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            when (status) {
                SailingStatus.OnTime -> Text(stringResource(R.string.details_on_time_message))
                is SailingStatus.Delayed -> Text(
                    stringResource(R.string.details_new_departure, Formatters.time(sailing.expectedDeparture, locale)),
                )
                is SailingStatus.Cancelled -> Text(stringResource(R.string.details_cancelled_message))
            }
            val reason = (status as? SailingStatus.Delayed)?.reason ?: (status as? SailingStatus.Cancelled)?.reason
            reason?.let { Text(stringResource(R.string.details_reason, it), style = MaterialTheme.typography.bodyMedium) }
            sailing.statusUpdatedAt?.let { updatedAt ->
                Text(
                    text = stringResource(
                        R.string.details_status_updated,
                        Formatters.time(updatedAt.atZone(ZoneId.systemDefault()), locale),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = content.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun JourneyCard(sailing: Sailing, locale: Locale) {
    val isDelayed = sailing.status is SailingStatus.Delayed
    val isCancelled = sailing.status is SailingStatus.Cancelled
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            JourneyStop(
                label = stringResource(R.string.details_departs),
                port = sailing.route.origin,
                expected = sailing.expectedDeparture,
                scheduled = sailing.scheduledDeparture.takeIf { isDelayed },
                isCancelled = isCancelled,
                locale = locale,
            )
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(12.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(2.dp)
                            .height(40.dp)
                            .padding(vertical = 2.dp),
                    ) { Surface(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxSize()) {} }
                }
                Spacer(Modifier.width(16.dp))
                Text(
                    text = stringResource(R.string.details_crossing, formatDuration(sailing.route.duration), sailing.route.vesselName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            JourneyStop(
                label = stringResource(R.string.details_arrives),
                port = sailing.route.destination,
                expected = sailing.expectedArrival,
                scheduled = sailing.scheduledArrival.takeIf { isDelayed },
                isCancelled = isCancelled,
                locale = locale,
                // Overnight crossings: make the arrival date explicit.
                showDate = sailing.expectedArrival.toLocalDate() != sailing.expectedDeparture.toLocalDate(),
            )
        }
    }
}

@Composable
private fun JourneyStop(
    label: String,
    port: Port,
    expected: ZonedDateTime,
    scheduled: ZonedDateTime?,
    isCancelled: Boolean,
    locale: Locale,
    showDate: Boolean = false,
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 6.dp)
                .size(12.dp),
        ) {}
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(port.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.details_port_line, port.city, port.code),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            scheduled?.let {
                Text(
                    text = Formatters.time(it, locale),
                    style = MaterialTheme.typography.labelMedium,
                    textDecoration = TextDecoration.LineThrough,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = Formatters.time(expected, locale),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (isCancelled) TextDecoration.LineThrough else null,
                color = if (scheduled != null) MaterialTheme.colorScheme.tertiary else Color.Unspecified,
            )
            if (showDate) {
                Text(
                    text = Formatters.shortDate(expected.toLocalDate(), locale),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = stringResource(R.string.details_local_time, Formatters.utcOffset(expected, locale)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoCard(sailing: Sailing, locale: Locale) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoRow(stringResource(R.string.details_vessel), sailing.route.vesselName)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            InfoRow(stringResource(R.string.details_duration), formatDuration(sailing.route.duration))
            sailing.route.priceFrom?.let { price ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(stringResource(R.string.details_price), stringResource(R.string.price_from, Formatters.price(price, locale)))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ShareButton(sailing: Sailing) {
    val context = LocalContext.current
    val text = shareText(sailing, currentLocale())
    val chooserTitle = stringResource(R.string.action_share)
    IconButton(
        onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            context.startActivity(Intent.createChooser(send, chooserTitle))
        },
    ) {
        Icon(painterResource(R.drawable.ic_share), contentDescription = chooserTitle)
    }
}

@Composable
private fun shareText(sailing: Sailing, locale: Locale): String {
    val route = sailing.route
    val status = when (val status = sailing.status) {
        SailingStatus.OnTime -> stringResource(R.string.status_on_time)
        is SailingStatus.Delayed -> stringResource(R.string.details_status_delayed, status.delay.toMinutes())
        is SailingStatus.Cancelled -> stringResource(R.string.status_cancelled)
    }
    return stringResource(
        R.string.share_text,
        route.origin.city,
        route.destination.city,
        Formatters.longDate(sailing.scheduledDeparture.toLocalDate(), locale),
        Formatters.time(sailing.expectedDeparture, locale),
        Formatters.time(sailing.expectedArrival, locale),
        route.vesselName,
        status,
    )
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun DelayedPreview() {
    SailwiseTheme {
        SailingDetailsContent(SailingDetailsUiState.Content(SailingsPreviewData.sailings[1], canBook = true), onBack = {}, onRetry = {})
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun CancelledPreview() {
    SailwiseTheme {
        SailingDetailsContent(SailingDetailsUiState.Content(SailingsPreviewData.sailings[2]), onBack = {}, onRetry = {})
    }
}

package dev.erencansever.sailwise.ui.boardingpass

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.erencansever.sailwise.R
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.ui.components.EmptyState
import dev.erencansever.sailwise.ui.components.LoadingState
import dev.erencansever.sailwise.ui.components.QrCode
import dev.erencansever.sailwise.ui.format.Formatters
import dev.erencansever.sailwise.ui.format.currentLocale
import dev.erencansever.sailwise.ui.navigation.BoardingPassRoute
import dev.erencansever.sailwise.ui.theme.SailwiseTheme
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun BoardingPassScreen(
    route: BoardingPassRoute,
    onBack: () -> Unit,
    viewModel: BoardingPassViewModel = hiltViewModel<BoardingPassViewModel, BoardingPassViewModel.Factory>(
        creationCallback = { factory -> factory.create(route) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MaxBrightness()
    BoardingPassContent(uiState, onBack)
}

/** Scanners read QR codes more reliably from a bright screen; restore the user's brightness on exit. */
@Composable
private fun MaxBrightness() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val attributes = window.attributes
        val previous = attributes.screenBrightness
        window.attributes = attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
        onDispose { window.attributes = window.attributes.apply { screenBrightness = previous } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BoardingPassContent(uiState: BoardingPassUiState, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.boarding_pass_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                BoardingPassUiState.Loading -> LoadingState()
                BoardingPassUiState.NotFound -> EmptyState(
                    iconRes = R.drawable.ic_trips,
                    title = stringResource(R.string.boarding_pass_not_found_title),
                    message = stringResource(R.string.boarding_pass_not_found_message),
                )
                is BoardingPassUiState.Content -> BoardingPass(uiState.trip)
            }
        }
    }
}

@Composable
private fun BoardingPass(trip: Trip) {
    val locale = currentLocale()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.route_title, trip.origin.city, trip.destination.city),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row {
                    Field(stringResource(R.string.boarding_pass_passenger), trip.passengerName, Modifier.weight(1f))
                    Field(stringResource(R.string.boarding_pass_reference), trip.bookingReference, alignEnd = true, monospace = true)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row {
                    Field(
                        label = stringResource(R.string.details_departs),
                        value = Formatters.time(trip.departure, locale),
                        caption = Formatters.shortDate(trip.departure.toLocalDate(), locale) + " · " + trip.origin.code,
                        modifier = Modifier.weight(1f),
                    )
                    Field(
                        label = stringResource(R.string.details_arrives),
                        value = Formatters.time(trip.arrival, locale),
                        caption = Formatters.shortDate(trip.arrival.toLocalDate(), locale) + " · " + trip.destination.code,
                        alignEnd = true,
                    )
                }
                Field(stringResource(R.string.details_vessel), trip.vesselName)

                // A QR code needs dark modules on a light background in both themes to scan reliably.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val qrDescription = stringResource(R.string.boarding_pass_qr_description, trip.bookingReference)
                    QrCode(
                        content = trip.boardingPassPayload(),
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .aspectRatio(1f)
                            .semantics { contentDescription = qrDescription },
                    )
                }
                Text(
                    text = stringResource(R.string.boarding_pass_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    alignEnd: Boolean = false,
    monospace: Boolean = false,
) {
    Column(modifier, horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (monospace) FontFamily.Monospace else null,
        )
        caption?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun BoardingPassPreview() {
    val istanbul = dev.erencansever.sailwise.domain.model.Port("TRYNK", "Yenikapı Ferry Terminal", "Istanbul", "TR", ZoneId.of("Europe/Istanbul"))
    val bursa = istanbul.copy(code = "TRGZY", name = "Güzelyalı Ferry Terminal", city = "Bursa")
    val trip = Trip(
        bookingReference = "SLW-7K3Q9P", passengerName = "Eren Cansever", sailingId = "ist-bur-20261220-0730",
        origin = istanbul, destination = bursa, vesselName = "MV Marmara Star",
        departure = ZonedDateTime.of(LocalDate.of(2026, 12, 20), LocalTime.of(7, 30), istanbul.zoneId),
        duration = Duration.ofMinutes(105), bookedAt = Instant.EPOCH,
    )
    SailwiseTheme { BoardingPassContent(BoardingPassUiState.Content(trip), onBack = {}) }
}

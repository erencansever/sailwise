package dev.erencansever.sailwise.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.erencansever.sailwise.R
import kotlinx.serialization.Serializable

/** Type-safe routes: Navigation Compose serializes these instead of using string paths. */
@Serializable
data object SailingsRoute

@Serializable
data object TripsRoute

/** Arguments are plain types: a LocalDate travels as its epoch day. */
@Serializable
data class SailingDetailsRoute(val sailingId: String, val epochDay: Long)

@Serializable
data class BoardingPassRoute(val bookingReference: String)

/** Destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    SAILINGS(SailingsRoute, R.string.nav_sailings, R.drawable.ic_sailings),
    TRIPS(TripsRoute, R.string.nav_trips, R.drawable.ic_trips),
}

package dev.erencansever.sailwise.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import dev.erencansever.sailwise.ui.boardingpass.BoardingPassScreen
import dev.erencansever.sailwise.ui.details.SailingDetailsScreen
import dev.erencansever.sailwise.ui.sailings.SailingsScreen
import dev.erencansever.sailwise.ui.trips.TripsScreen

@Composable
fun SailwiseNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = SailingsRoute,
        modifier = modifier,
    ) {
        composable<SailingsRoute> {
            SailingsScreen(
                onSailingClick = { sailing ->
                    navController.navigate(
                        SailingDetailsRoute(
                            sailingId = sailing.id,
                            epochDay = sailing.scheduledDeparture.toLocalDate().toEpochDay(),
                        ),
                    )
                },
            )
        }
        composable<TripsRoute> {
            TripsScreen(onTripClick = { trip -> navController.navigate(BoardingPassRoute(trip.bookingReference)) })
        }
        composable<SailingDetailsRoute> { backStackEntry ->
            SailingDetailsScreen(
                route = backStackEntry.toRoute(),
                onBack = { navController.navigateUp() },
                onShowBoardingPass = { reference -> navController.navigate(BoardingPassRoute(reference)) },
            )
        }
        composable<BoardingPassRoute> { backStackEntry ->
            BoardingPassScreen(route = backStackEntry.toRoute(), onBack = { navController.navigateUp() })
        }
    }
}

/**
 * Switches tabs without growing the back stack: each tab keeps its own state
 * and pressing back from any tab returns to the start destination.
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

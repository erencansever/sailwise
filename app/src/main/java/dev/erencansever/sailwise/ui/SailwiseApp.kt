package dev.erencansever.sailwise.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.erencansever.sailwise.ui.navigation.SailwiseNavHost
import dev.erencansever.sailwise.ui.navigation.TopLevelDestination
import dev.erencansever.sailwise.ui.navigation.navigateToTopLevel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SailwiseApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    // Null on detail screens: they bring their own top bar (with back) and hide the bottom bar.
    val currentTopLevel = if (currentDestination == null) {
        TopLevelDestination.SAILINGS
    } else {
        TopLevelDestination.entries.firstOrNull { destination ->
            currentDestination.hierarchy.any { it.hasRoute(destination.route::class) }
        }
    }

    Scaffold(
        topBar = {
            if (currentTopLevel != null) {
                CenterAlignedTopAppBar(title = { Text(stringResource(currentTopLevel.labelRes)) })
            }
        },
        bottomBar = {
            if (currentTopLevel != null) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = destination == currentTopLevel,
                            onClick = { navController.navigateToTopLevel(destination) },
                            icon = { Icon(painterResource(destination.iconRes), contentDescription = null) },
                            label = { Text(stringResource(destination.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        SailwiseNavHost(
            navController = navController,
            // consumeWindowInsets stops nested Scaffolds (detail screens) from applying system bar insets twice.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

package localhost.company.myapplication.presentation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import localhost.company.myapplication.presentation.screens.current_visit.CurrentVisitScreen
import localhost.company.myapplication.presentation.screens.history.HistoryScreen
import localhost.company.myapplication.presentation.screens.visit_details.VisitDetailsScreen

/** The screen underneath moves this many times less than the one sliding over it. */
private const val PARALLAX = 4

/** Calls [onReady] once there is something to show, so that the splash screen can go away. */
@Composable
fun App(onReady: () -> Unit) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val isOnCurrentVisit = currentEntry?.destination?.hasRoute<CurrentVisitRoute>()

    // Android can bring the app back on another screen, where the current visit isn't loaded.
    LaunchedEffect(isOnCurrentVisit) {
        if (isOnCurrentVisit == false) onReady()
    }

    NavHost(
        navController = navController,
        startDestination = CurrentVisitRoute,
        enterTransition = { slideIntoContainer(SlideDirection.Start) },
        exitTransition = { slideOutOfContainer(SlideDirection.Start) { it / PARALLAX } },
        popEnterTransition = { slideIntoContainer(SlideDirection.End) { it / PARALLAX } },
        popExitTransition = { slideOutOfContainer(SlideDirection.End) },
    ) {
        composable<CurrentVisitRoute> {
            CurrentVisitScreen(
                onLoaded = onReady,
                onHistoryClick = {
                    navController.navigate(HistoryRoute) { launchSingleTop = true }
                },
                onVisitFinished = { visitId ->
                    navController.navigate(VisitDetailsRoute(visitId)) { launchSingleTop = true }
                },
            )
        }
        composable<HistoryRoute> {
            HistoryScreen(
                onBack = { navController.popBackStack(HistoryRoute, inclusive = true) },
                onVisitClick = { visitId ->
                    navController.navigate(VisitDetailsRoute(visitId)) { launchSingleTop = true }
                },
            )
        }
        composable<VisitDetailsRoute> {
            VisitDetailsScreen(
                onBack = { navController.popBackStack<VisitDetailsRoute>(inclusive = true) },
            )
        }
    }
}

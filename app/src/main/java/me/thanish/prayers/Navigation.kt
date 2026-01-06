package me.thanish.prayers

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import me.thanish.prayers.domain.FirstLaunch
import me.thanish.prayers.routes.compass.QiblaState
import me.thanish.prayers.routes.defaultRoute
import me.thanish.prayers.routes.routes
import me.thanish.prayers.theme.components.BottomBar
import me.thanish.prayers.theme.components.NotificationPermissionDialog

@Composable
fun Navigation() {
    val nav = rememberNavController()
    val context = LocalContext.current
    var showPermissionDialog by remember { mutableStateOf(FirstLaunch.isFirstLaunch(context)) }

    // Initialize Qibla state once on app launch
    LaunchedEffect(Unit) {
        QiblaState.initialize(context)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = { BottomBar(nav) }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)

        NavHost(
            navController = nav,
            startDestination = defaultRoute.name,
            enterTransition = {
                // Determine direction based on route order
                val fromIndex = routes.indexOfFirst { it.name == initialState.destination.route }
                val toIndex = routes.indexOfFirst { it.name == targetState.destination.route }

                if (toIndex > fromIndex) {
                    // Moving to the right (next page)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                } else {
                    // Moving to the left (previous page)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            },
            exitTransition = {
                val fromIndex = routes.indexOfFirst { it.name == initialState.destination.route }
                val toIndex = routes.indexOfFirst { it.name == targetState.destination.route }

                if (toIndex > fromIndex) {
                    // Moving to the right (next page)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                } else {
                    // Moving to the left (previous page)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeOut(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        ) {
            routes.forEach() { r -> composable(route = r.name) { r.content(nav, modifier) } }
        }
    }

    // Show notification permission dialog on first launch
    if (showPermissionDialog) {
        NotificationPermissionDialog(
            onDismiss = { showPermissionDialog = false }
        )
    }
}

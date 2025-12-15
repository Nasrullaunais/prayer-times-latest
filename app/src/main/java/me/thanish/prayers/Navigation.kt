package me.thanish.prayers

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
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
import me.thanish.prayers.routes.defaultRoute
import me.thanish.prayers.routes.routes
import me.thanish.prayers.theme.components.BottomBar
import me.thanish.prayers.theme.components.NotificationPermissionDialog

@Composable
fun Navigation() {
    val nav = rememberNavController()
    val context = LocalContext.current
    var showPermissionDialog by remember { mutableStateOf(FirstLaunch.isFirstLaunch(context)) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = { BottomBar(nav) }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)

        NavHost(navController = nav, startDestination = defaultRoute.name) {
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

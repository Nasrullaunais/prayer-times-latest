package me.thanish.prayers.theme.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import me.thanish.prayers.routes.RouteType
import me.thanish.prayers.routes.routes

@Composable
fun BottomBar(nav: NavController) {
    NavigationBar(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        routes
            .filter { it.type == RouteType.PRIMARY }
            .forEach { r ->
                val isCurrent = getCurrentRoute(nav) == r.name
                val routeText = r.getLabel(LocalContext.current)
                val routeIcon = r.icon().let { routeIcons ->
                    if (isCurrent) routeIcons.first else routeIcons.second
                }

                NavigationBarItem(
                    icon = { Icon(routeIcon, contentDescription = routeText) },
                    label = { Text(routeText) },
                    selected = isCurrent,
                    onClick = { nav.navigate(r.name) }
                )
            }
    }
}

@Composable
fun getCurrentRoute(navController: NavController): String? {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    return navBackStackEntry?.destination?.route
}

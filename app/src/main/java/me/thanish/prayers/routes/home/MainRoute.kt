package me.thanish.prayers.routes.home


import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import me.thanish.prayers.R
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.routes.RouteSpec
import me.thanish.prayers.routes.RouteType
import me.thanish.prayers.routes.home.components.MainRouteContent
import me.thanish.prayers.routes.home.components.MainRouteHeading
import me.thanish.prayers.theme.PrayersTheme
import java.time.LocalDate

/**
 * Describes the route to use with navigation.
 */
val MainRouteSpec = RouteSpec(
    name = "main",
    text = R.string.route_home_name,
    type = RouteType.PRIMARY,
    icon = { Pair(Icons.Filled.DateRange, Icons.Outlined.DateRange) },
    content = { nav: NavController, modifier: Modifier -> MainRoute(nav, modifier) }
)

/**
 * The main route with all the states and event handlers.
 */
@Composable
fun MainRoute(nav: NavController, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val method by remember { mutableStateOf(PrayerTimeMethod.get(context)) }
    val city by remember { mutableStateOf(PrayerTimeCity.get(context)) }
    var date by remember { mutableStateOf(PrayerTimeTable.getDisplayDate()) }

    val onDateChange = { selectedDate: LocalDate ->
        date = selectedDate
    }

    MainRouteView(method, city, date, onDateChange, modifier)
}

/**
 * The main route view without any states or event handlers.
 */
@Composable
fun MainRouteView(
    method: PrayerTimeMethod,
    city: PrayerTimeCity,
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            MainRouteHeading(date)
            Spacer(modifier = Modifier.height(32.dp))
            MainRouteContent(
                method = method,
                city = city,
                initialDate = date,
                onDateChange = onDateChange,
                modifier = Modifier.weight(1f) // Fill remaining space dynamically
            )
        }
    }
}

/**
 * Preview of the main route with some example data.
 */
@Preview
@Composable
fun MainRoutePreview() {
    val method = PrayerTimeMethod.acju
    val city = PrayerTimeCity.colombo
    val date = PrayerTimeTable.getDisplayDate()

    PrayersTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            MainRouteView(method, city, date, {}, modifier = Modifier.padding(innerPadding))
        }
    }
}

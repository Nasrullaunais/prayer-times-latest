package me.thanish.prayers.routes.home.components


import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.thanish.prayers.R
import me.thanish.prayers.domain.HijriCalendarOffset
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MainRouteHeading(date: LocalDate) {
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.route_home_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.typography.headlineLarge.color
            )
            Text(
                text = "${getDefaultDateString(date)}  |  ${getHijrahDateString(date, context)}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.typography.headlineSmall.color,
                modifier = Modifier.alpha(0.85f)
            )
        }
    }
}

/**
 * getDefaultDateString returns the date string with current locale
 */
fun getDefaultDateString(date: LocalDate): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy")
    return date.format(formatter)
}

/**
 * getHijrahDateString returns the hijrah date string with current locale
 */
fun getHijrahDateString(date: LocalDate, context: Context): String {
    val offsetDays = HijriCalendarOffset.get(context).offset.toLong()
    val formatter = DateTimeFormatter.ofPattern("d MMM u", Locale.forLanguageTag("ar"))
    return HijrahDate.from(date.plusDays(offsetDays)).format(formatter) + " هـ"
}

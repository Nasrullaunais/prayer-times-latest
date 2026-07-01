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
import me.thanish.prayers.domain.PrayerTimeTable
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MainRouteHeading(date: LocalDate) {
    val context = LocalContext.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(
            text = stringResource(R.string.route_home_title),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${getDefaultDateString(date)}  |  ${getHijrahDateString(date, context)}",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    return HijrahDate.from(PrayerTimeTable.getHijriDisplayDate().plusDays(offsetDays)).format(formatter) + " هـ"
}

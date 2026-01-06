package me.thanish.prayers.widget.nextprayer

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import me.thanish.prayers.domain.PrayerTime
import java.time.format.DateTimeFormatter

@Composable
fun WidgetContent(prayerTime: PrayerTime) {
    val context = LocalContext.current
    val formatter = DateTimeFormatter.ofPattern("h:mm a")
    val timeString = prayerTime.time.toLocalTime().format(formatter)
    val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    val fontSizeSmall = if (isSamsung) 26.sp else 20.sp
    val fontSizeMedium = if (isSamsung) 36.sp else 30.sp


    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = prayerTime.type.getLabel(context),
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSmall,
                color = GlanceTheme.colors.onSurface,
                fontFamily = FontFamily("inter")
            )
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = timeString,
            style = TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = fontSizeMedium,
                color = GlanceTheme.colors.primary,
                fontFamily = FontFamily("inter")
            )
        )
    }
}

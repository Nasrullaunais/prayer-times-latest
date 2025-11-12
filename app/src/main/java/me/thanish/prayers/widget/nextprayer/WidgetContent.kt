package me.thanish.prayers.widget.nextprayer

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

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = prayerTime.type.getLabel(context),
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = GlanceTheme.colors.onSurface
            )
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = timeString,
            style = TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = 22.sp,
                color = GlanceTheme.colors.primary
            )
        )
    }
}


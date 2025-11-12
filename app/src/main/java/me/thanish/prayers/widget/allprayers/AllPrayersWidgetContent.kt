package me.thanish.prayers.widget.allprayers

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeTable
import java.time.format.DateTimeFormatter

@Composable
fun AllPrayersWidgetContent(prayerTable: PrayerTimeTable) {
    val context = LocalContext.current
    val formatter = DateTimeFormatter.ofPattern("h:mm a")

    // Get next prayer for highlighting
    val nextPrayer = PrayerTime.getNextPrayer(context, prayerTable.method, prayerTable.city)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.Top
    ) {
        // Header
//        Text(
//            text = "Prayer Times",
//            style = TextStyle(
//                fontWeight = FontWeight.Bold,
//                fontSize = 16.sp,
//                color = GlanceTheme.colors.primary
//            ),
//        )

        Spacer(GlanceModifier.height(10.dp))

        // All prayer times
        Column(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            val prayers = prayerTable.toList().filter { it.type.shouldNotify() }
            prayers.forEachIndexed { index, prayer ->
                val isNext = prayer.type == nextPrayer.type
                val timeString = prayer.time.toLocalTime().format(formatter)

                PrayerRow(
                    name = prayer.type.getLabel(context),
                    time = timeString,
                    isNext = isNext
                )

                // Add spacer between rows, but not after the last one
                if (index < prayers.size - 1) {
                    Spacer(GlanceModifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
fun PrayerRow(name: String, time: String, isNext: Boolean) {
    // Lighter blue with better opacity for next prayer highlight
    val bgColor = if (isNext) Color(0x30448AFF) else Color.Transparent

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(bgColor)
            .cornerRadius(8.dp)
            .padding(vertical = 6.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                color = GlanceTheme.colors.onSurface
            ),
            modifier = GlanceModifier.defaultWeight()
        )

        Text(
            text = time,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                color = GlanceTheme.colors.onSurface,
                textAlign = TextAlign.End
            )
        )
    }
}


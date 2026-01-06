package me.thanish.prayers.widget.allprayers

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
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
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import me.thanish.prayers.R
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeTable
import java.time.format.DateTimeFormatter

@Composable
fun AllPrayersWidgetContent(prayerTable: PrayerTimeTable, providedSize: androidx.compose.ui.unit.DpSize) {
    val context = LocalContext.current
    val size = providedSize
    val formatter = DateTimeFormatter.ofPattern("h:mm a")

    // Get next prayer for highlighting
    val nextPrayer = PrayerTime.getNextPrayer(context, prayerTable.method, prayerTable.city)

    // Calculate available height for prayers
    val prayers = prayerTable.toList().filter { it.type.shouldNotify() }
    val prayerCount = prayers.size

    // Get widget dimensions in dp
    val widgetHeight = size.height
    val widgetWidth = size.width

    // Determine if widget is narrow enough to hide prayer names
    val showOnlyTimes = widgetWidth.value < 100f

    // Elegant padding with breathing room
    val containerPadding = 8.dp
    val totalContainerPadding = containerPadding * 2

    // Each row gets proportional height after padding
    val availableHeight = widgetHeight - totalContainerPadding
    val rowHeight = if (prayerCount > 0) (availableHeight.value / prayerCount).dp else 0.dp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(containerPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        prayers.forEachIndexed { index, prayer ->
            val isNext = prayer.type == nextPrayer.type
            val timeString = prayer.time.toLocalTime().format(formatter)

            PrayerRow(
                name = prayer.type.getLabel(context),
                time = timeString,
                isNext = isNext,
                rowHeight = rowHeight,
                widgetHeight = widgetHeight,
                widgetWidth = widgetWidth,
                showOnlyTimes = showOnlyTimes
            )
        }
    }

}

@Composable
fun PrayerRow(
    name: String,
    time: String,
    isNext: Boolean,
    rowHeight: androidx.compose.ui.unit.Dp,
    widgetHeight: androidx.compose.ui.unit.Dp,
    widgetWidth: androidx.compose.ui.unit.Dp,
    showOnlyTimes: Boolean
) {
    // Modern, elegant design with subtle highlighting for next prayer
    val bgColor = if (isNext) {
        Color(0x40448AFF) // Subtle blue highlight
    } else {
        Color.Transparent
    }

    // Elegant border accent for next prayer
    val accentColor = if (isNext) {
        Color(0xFF448AFF)
    } else {
        Color.Transparent
    }

    // Refined font scaling - reduced by ~20% for more elegant appearance
    val heightBasedSize = (rowHeight.value * 0.38f).coerceIn(10f, 48f)
    val availableWidth = widgetWidth.value - 28f
    val widthBasedSize = (availableWidth / 10f).coerceIn(10f, 48f)
    val baseFontSize = minOf(heightBasedSize, widthBasedSize)

    // More modest font sizes for elegance
    val normalFontSize = baseFontSize.sp
    val nextFontSize = (baseFontSize + 1.5f).coerceAtMost(50f).sp

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(rowHeight)
            .background(bgColor)
            .cornerRadius(
                if (isNext) {
                    (rowHeight.value * 0.2f).dp.coerceAtMost(16.dp)
                } else {
                    (rowHeight.value * 0.12f).dp.coerceAtMost(12.dp)
                }
            )
            .padding(
                vertical = (rowHeight.value * 0.15f).dp.coerceAtLeast(2.dp).coerceAtMost(12.dp),
                horizontal = (rowHeight.value * 0.18f).dp.coerceAtLeast(8.dp).coerceAtMost(14.dp)
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = if (showOnlyTimes) Alignment.CenterHorizontally else Alignment.Start
    ) {
        // Only show prayer name if widget is wide enough
        if (!showOnlyTimes) {
            Text(
                text = name,
                style = TextStyle(
                    fontSize = if (isNext) nextFontSize else normalFontSize,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                    color = if (isNext) {
                        GlanceTheme.colors.primary
                    } else {
                        GlanceTheme.colors.onSurface
                    },
                    fontFamily = FontFamily("inter")
                ),
                modifier = GlanceModifier.defaultWeight()
            )
        }

        Text(
            text = time,
            style = TextStyle(
                fontSize = if (isNext) nextFontSize else normalFontSize,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                color = if (isNext) {
                    GlanceTheme.colors.primary
                } else {
                    GlanceTheme.colors.onSurface
                },
                textAlign = if (showOnlyTimes) TextAlign.Center else TextAlign.End,
                fontFamily = FontFamily("inter")
            )
        )
    }
}

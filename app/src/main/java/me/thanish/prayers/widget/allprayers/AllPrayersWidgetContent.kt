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
    val size = LocalSize.current
    val formatter = DateTimeFormatter.ofPattern("h:mm a")

    // Get next prayer for highlighting
    val nextPrayer = PrayerTime.getNextPrayer(context, prayerTable.method, prayerTable.city)

    // Detect Samsung devices for font scaling with increased boost for One UI 7
    val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    // Don't apply extra scaling on non-Samsung devices - base calculation is now sufficient
    val fontScale = if (isSamsung) 1.4f else 1.0f

    // Calculate available height for prayers
    val prayers = prayerTable.toList().filter { it.type.shouldNotify() }
    val prayerCount = prayers.size

    // Get widget dimensions in dp
    val widgetHeight = size.height
    val widgetWidth = size.width

    // Determine if widget is narrow enough to hide prayer names
    // If width is less than 150dp, hide names and show only times
    val showOnlyTimes = widgetWidth.value < 100f

    // Calculate dynamic row height to fill entire widget
    val totalPadding = 16.dp // 8.dp padding on each side (reduced from 20.dp)
    val spacingBetweenRows = 2.dp // Reduced from 6.dp to fit more compactly
    val totalSpacing = spacingBetweenRows.value * (prayerCount - 1).coerceAtLeast(0)
    val availableHeight = widgetHeight - totalPadding - totalSpacing.dp

    // Each row gets equal height to fill the entire available space
    // Distribute available height evenly among all prayer rows
    val rowHeight = if (prayerCount > 0) (availableHeight.value / prayerCount).dp else 0.dp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(8.dp), // Reduced from 10.dp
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
                widgetWidth = widgetWidth,
                fontScale = fontScale,
                showOnlyTimes = showOnlyTimes
            )

            // Add spacing between rows (except after the last row)
            if (index < prayers.size - 1) {
                Spacer(GlanceModifier.height(spacingBetweenRows))
            }
        }
    }

}

@Composable
fun PrayerRow(
    name: String,
    time: String,
    isNext: Boolean,
    rowHeight: androidx.compose.ui.unit.Dp,
    widgetWidth: androidx.compose.ui.unit.Dp,
    fontScale: Float,
    showOnlyTimes: Boolean
) {
    // More expressive glassmorphism colors with stronger highlighting for next prayer
    val bgColor = if (isNext) Color(0x55448AFF) else Color.Transparent

    // Calculate font size based on row height primarily, with width as backup constraint
    // Height-based calculation - much more aggressive scaling for better readability
    val heightBasedSize = (rowHeight.value * 0.60f).coerceIn(12f, 56f) // Balanced minimum size

    // Width-based calculation - more lenient to not restrict height-based scaling too much
    val availableWidth = widgetWidth.value - 32f // subtract reduced padding
    val widthBasedSize = (availableWidth / 10f).coerceIn(12f, 56f) // More generous divisor

    // Use height-based primarily, only constrain if width is really too small
    // This ensures fonts scale with widget size instead of being stuck at minimum
    val baseFontSize = if (widgetWidth.value < 150f) {
        minOf(heightBasedSize, widthBasedSize) // Constrain for very narrow widgets
    } else {
        heightBasedSize // Use height-based for normal widgets (scales properly)
    }

    // Apply font scaling (1.0x for non-Samsung, 1.4x for Samsung)
    val normalFontSize = (baseFontSize * fontScale).sp
    val nextFontSize = ((baseFontSize + 3f) * fontScale).sp // Increased difference

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(rowHeight)
            .background(bgColor)
            .cornerRadius(8.dp)
            .padding(vertical = 3.dp, horizontal = 8.dp), // Reduced padding for more compact layout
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
                    color = GlanceTheme.colors.onSurface
                ),
                modifier = GlanceModifier.defaultWeight()
            )
        }

        Text(
            text = time,
            style = TextStyle(
                fontSize = if (isNext) nextFontSize else normalFontSize,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                color = GlanceTheme.colors.onSurface,
                textAlign = if (showOnlyTimes) TextAlign.Center else TextAlign.End
            )
        )
    }
}


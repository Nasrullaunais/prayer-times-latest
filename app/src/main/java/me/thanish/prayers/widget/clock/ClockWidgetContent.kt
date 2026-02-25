package me.thanish.prayers.widget.clock

import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import me.thanish.prayers.R
import me.thanish.prayers.domain.PrayerTimeTable

@Composable
fun ClockWidgetContent(prayerTable: PrayerTimeTable, providedSize: androidx.compose.ui.unit.DpSize) {
    val context = LocalContext.current

    // Generate bitmaps for background shapes
    val density = context.resources.displayMetrics.density
    val sizeDp = 105.dp
    val sizePx = (sizeDp.value * density).toInt()

    // Generate pure white bitmaps so they can be tinted by the ImageView in the layout
    val cookieBitmap = ShapeGenerator.generateCookieBitmap(sizePx, sizePx, Color.WHITE)
    val hexagonBitmap = ShapeGenerator.generateHexagonBitmap(sizePx, sizePx, Color.WHITE)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Clock Section (Centered)
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hour
            AndroidRemoteViews(
                remoteViews = RemoteViews(context.packageName, R.layout.widget_clock_hour).apply {
                    setImageViewBitmap(R.id.clock_background, cookieBitmap)
                },
                modifier = GlanceModifier.width(sizeDp).height(sizeDp)
            )

            Spacer(modifier = GlanceModifier.width(12.dp))

            // Minute
            AndroidRemoteViews(
                remoteViews = RemoteViews(context.packageName, R.layout.widget_clock_minute).apply {
                    setImageViewBitmap(R.id.clock_background, hexagonBitmap)
                },
                modifier = GlanceModifier.width(sizeDp).height(sizeDp)
            )
        }
    }
}

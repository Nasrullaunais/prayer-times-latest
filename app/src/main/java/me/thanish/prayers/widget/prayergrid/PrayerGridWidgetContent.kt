package me.thanish.prayers.widget.prayergrid

import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import me.thanish.prayers.MainActivity
import me.thanish.prayers.R
import me.thanish.prayers.domain.HijriCalendarOffset
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeTable
import me.thanish.prayers.domain.PrayerTimeType
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PrayerGridWidgetContent(prayerTable: PrayerTimeTable, providedSize: androidx.compose.ui.unit.DpSize) {
    val context = LocalContext.current
    // Get the next prayer that hasn't started yet
    val nextPrayer = PrayerTime.getNextPrayer(context, prayerTable.method, prayerTable.city)

    // Dynamic scaling logic
    // We use a reference size of 310dp x 160dp (typical 4x2 widget size)
    // We clamp the scale to prevent the UI from becoming too small or too large
    val width = providedSize.width.value
    val height = providedSize.height.value
    val widthScale = width / 310f
    val heightScale = height / 160f
    val scale = kotlin.math.min(widthScale, heightScale).coerceIn(0.75f, 1.3f)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding((12 * scale).dp)
            .clickable(actionStartActivity(android.content.Intent(context, MainActivity::class.java))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Top Row: Date and Hijri
        TopRow(
            prayerTable = prayerTable,
            context = context,
            scale = scale,
            modifier = GlanceModifier.padding(bottom = (8 * scale).dp)
        )

        // Middle: Grid of prayers
        PrayerGrid(
            prayerTable = prayerTable,
            nextPrayer = nextPrayer,
            scale = scale,
            modifier = GlanceModifier.defaultWeight()
        )

        Spacer(modifier = GlanceModifier.height((4 * scale).dp))

        // Bottom: Location and Next Prayer Countdown
        BottomRow(
            prayerTable = prayerTable,
            nextPrayer = nextPrayer,
            context = context,
            scale = scale
        )
    }
}

@Composable
private fun TopRow(
    prayerTable: PrayerTimeTable,
    context: Context,
    scale: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMMM d", Locale.getDefault())
    val dateString = prayerTable.date.format(dateFormatter)

    val offsetDays = HijriCalendarOffset.get(context).offset.toLong()
    val hijrahDate = HijrahDate.from(prayerTable.date.plusDays(offsetDays))
    // Use default locale for Hijri date to attempt to match system language (e.g. English month names)
    val hijriFormatter = DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())
    val hijriString = hijrahDate.format(hijriFormatter)

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dateString,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = (14 * scale).sp,
                fontWeight = FontWeight.Medium
            )
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Text(
            text = hijriString,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = (14 * scale).sp
            )
        )
    }
}

@Composable
private fun PrayerGrid(
    prayerTable: PrayerTimeTable,
    nextPrayer: PrayerTime,
    scale: Float,
    modifier: GlanceModifier
) {
    val prayers = listOf(
        prayerTable.fajr,
        prayerTable.dhohr,
        prayerTable.asr,
        prayerTable.maghrib,
        prayerTable.isha
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(16.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        prayers.forEach { prayer ->
            PrayerItem(
                prayer = prayer,
                // More precise comparison: match both type and time to avoid highlighting multiple prayers
                isNext = prayer.type == nextPrayer.type && prayer.time == nextPrayer.time,
                scale = scale,
                modifier = GlanceModifier.defaultWeight().padding(vertical = (8 * scale).dp)
            )
        }
    }
}

@Composable
private fun PrayerItem(prayer: PrayerTime, isNext: Boolean, scale: Float, modifier: GlanceModifier) {
    val context = LocalContext.current
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm")

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = prayer.type.getLabel(context),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = (13 * scale).sp,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
            )
        )

        Spacer(modifier = GlanceModifier.height((4 * scale).dp))

        var boxModifier = GlanceModifier.cornerRadius((8 * scale).dp)
        if (isNext) {
            boxModifier = boxModifier.background(GlanceTheme.colors.primary)
        } else {
            boxModifier = boxModifier.background(Color.Transparent)
        }

        Box(
            modifier = boxModifier
                .padding(horizontal = (8 * scale).dp, vertical = (4 * scale).dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = prayer.time.format(timeFormatter),
                style = TextStyle(
                    color = if (isNext) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurfaceVariant,
                    fontSize = (15 * scale).sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun BottomRow(
    prayerTable: PrayerTimeTable,
    nextPrayer: PrayerTime,
    context: Context,
    scale: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val now = System.currentTimeMillis()
    val iqamahTargetDelay = 10 * 60 * 1000L
    val maxDisplayDelay = 15 * 60 * 1000L

    // Check if we're in the iqamah window (prayer time to 15 minutes after)
    val currentIqamahPrayer = prayerTable.toList().firstOrNull { prayer ->
        // Skip shuruk as it doesn't have iqamah
        if (prayer.type == PrayerTimeType.shuruk) return@firstOrNull false
        val prayerTimeMillis = prayer.getEpochMilli()
        // Check if current time is within the iqamah window
        now >= prayerTimeMillis && now < (prayerTimeMillis + maxDisplayDelay)
    }

    if (currentIqamahPrayer != null) {
        val prayerTimeMillis = currentIqamahPrayer.getEpochMilli()
        val iqamahTimeMillis = prayerTimeMillis + iqamahTargetDelay
        val stopTimeMillis = prayerTimeMillis + maxDisplayDelay

        // Schedule update at Iqamah time (to switch to red) if we haven't passed it yet
        if (now < iqamahTimeMillis) {
            PrayerGridWidgetAlarmReceiver.scheduleOneTimeUpdate(context, iqamahTimeMillis, 0)
        }
        // Schedule update at Stop time (to switch back to normal view)
        PrayerGridWidgetAlarmReceiver.scheduleOneTimeUpdate(context, stopTimeMillis, 1)

        // OPTIMIZATION: Stop repeating updates while Chronometer is running to save battery
        PrayerGridWidgetAlarmReceiver.cancelRepeatingUpdates(context)

        val isOvertime = now >= iqamahTimeMillis
        val backgroundColor = if (isOvertime) Color(0xFFB00020) else Color(0xFF2E7D32)
        val prayerName = currentIqamahPrayer.type.getLabel(context)

        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(ColorProvider(backgroundColor))
                .cornerRadius(16.dp)
                .padding(vertical = (12 * scale).dp, horizontal = (16 * scale).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AndroidRemoteViews(
                remoteViews = RemoteViews(context.packageName, R.layout.widget_iqamah_countdown).apply {
                    // Set Prayer Name
                    setTextViewText(R.id.iqamah_prayer_name, prayerName)
                    setTextViewTextSize(R.id.iqamah_prayer_name, TypedValue.COMPLEX_UNIT_SP, 13 * scale)

                    // Set Countdown
                    setChronometer(
                        R.id.iqamah_countdown,
                        android.os.SystemClock.elapsedRealtime() + (iqamahTimeMillis - now),
                        "%s",
                        true
                    )
                    setTextViewTextSize(R.id.iqamah_countdown, TypedValue.COMPLEX_UNIT_SP, 13 * scale)
                },
                modifier = GlanceModifier.fillMaxWidth()
            )
        }
    } else {
        // Ensure repeating updates are active for accurate "time until" display
        PrayerGridWidgetAlarmReceiver.scheduleRepeatingUpdates(context)

        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(16.dp)
                .padding(vertical = (12 * scale).dp, horizontal = (16 * scale).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = prayerTable.city.getLabel(context),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = (13 * scale).sp
                )
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            // Recalculate time until next prayer for accurate display
            val untilString = nextPrayer.getUntilString(context)

            Text(
                text = "${nextPrayer.type.getLabel(context)} $untilString",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

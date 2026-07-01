package me.thanish.prayers.widget.prayergrid

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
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

private const val TAG = "PrayerGridContent"

/** Iqamah countdown duration: 10 minutes after adhan */
private const val COUNTDOWN_DURATION_MILLIS = 10 * 60 * 1000L

/**
 * Minimum remaining millis required to enter/remain in countdown state.
 *
 * If <2 s remain the Chronometer would hit 0 and start displaying negative values
 * before the "end" alarm has a chance to fire and re-render the widget. Treating
 * this tail window as already-expired prevents any visible negative countdown.
 */
private const val COUNTDOWN_MIN_REMAINING_MILLIS = 2_000L

/**
 * Finds the prayer currently in its iqamah countdown window (if any).
 * Returns the prayer and the remaining millis, or null if no countdown is active.
 *
 * A small COUNTDOWN_MIN_REMAINING_MILLIS guard is applied so that the Chronometer
 * is never rendered with near-zero time — which would let it tick into negative
 * territory before the end-alarm fires and replaces it with normal state.
 */
private fun findActiveCountdown(prayerTable: PrayerTimeTable): Pair<PrayerTime, Long>? {
    val now = System.currentTimeMillis()
    for (prayer in prayerTable.toList()) {
        if (prayer.type == PrayerTimeType.shuruk) continue
        val start = prayer.getEpochMilli()
        val end = start + COUNTDOWN_DURATION_MILLIS
        val remaining = end - now
        if (now >= start && remaining > COUNTDOWN_MIN_REMAINING_MILLIS) {
            return prayer to remaining
        }
    }
    return null
}

@Composable
fun PrayerGridWidgetContent(prayerTable: PrayerTimeTable, providedSize: androidx.compose.ui.unit.DpSize) {
    val context = LocalContext.current

    // Detect countdown state
    val countdown = findActiveCountdown(prayerTable)
    val prayerInCountdown = countdown?.first
    val remainingMillis = countdown?.second ?: 0L

    Log.d(TAG, if (prayerInCountdown != null)
        "Countdown active: ${prayerInCountdown.type.name} — ${remainingMillis / 1000}s left"
    else "No countdown active")

    // Determine "next prayer" for the grid highlight.
    // During countdown the current adhan prayer is ongoing, so highlight the one after it.
    val nextPrayer = if (prayerInCountdown != null) {
        PrayerTime.getNext(context, prayerTable.method, prayerTable.city, 10)
            .firstOrNull { it.time.isAfter(prayerInCountdown.time.plusMinutes(1)) }
            ?: PrayerTime.getNextPrayer(context, prayerTable.method, prayerTable.city)
    } else {
        PrayerTime.getNextPrayer(context, prayerTable.method, prayerTable.city)
    }

    // Dynamic scaling based on widget size (reference: 310×160 dp)
    val widthScale = providedSize.width.value / 310f
    val heightScale = providedSize.height.value / 160f
    // sizeScale drives all dp-based layout values (padding, widths, heights).
    val sizeScale = kotlin.math.min(widthScale, heightScale).coerceIn(0.75f, 1.4f)
    val paddingScale = (((widthScale + heightScale) / 2f) * 0.95f).coerceIn(0.75f, 1.4f)
    // textScale drives all sp-based font sizes. Dividing by the system fontScale
    // neutralises accessibility font-size changes so that text is always sized
    // relative to the widget's physical pixel budget, not the user's font preference.
    // This is the standard approach for fixed-size widget containers.
    val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
    val textScale = (sizeScale / fontScale).coerceIn(0.45f, 1.4f)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = (12 * sizeScale).dp, vertical = (12 * paddingScale).dp)
            .clickable(actionStartActivity(android.content.Intent(context, MainActivity::class.java))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopRow(
            prayerTable = prayerTable,
            context = context,
            textScale = textScale,
            sizeScale = sizeScale,
            paddingScale = paddingScale,
            modifier = GlanceModifier.padding(bottom = (4 * paddingScale).dp)
        )

        Spacer(modifier = GlanceModifier.height((4 * paddingScale).dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrayerGrid(
                prayerTable = prayerTable,
                nextPrayer = nextPrayer,
                textScale = textScale,
                paddingScale = paddingScale,
                modifier = GlanceModifier
            )
        }

        Spacer(modifier = GlanceModifier.height((4 * paddingScale).dp))

        BottomRow(
            prayerTable = prayerTable,
            nextPrayer = nextPrayer,
            prayerInCountdown = prayerInCountdown,
            remainingMillis = remainingMillis,
            context = context,
            textScale = textScale,
            sizeScale = sizeScale,
            paddingScale = paddingScale
        )
    }
}

@Composable
private fun TopRow(
    prayerTable: PrayerTimeTable,
    context: Context,
    textScale: Float,
    sizeScale: Float,
    paddingScale: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    val dateString = prayerTable.displayDate.format(dateFormatter)

    val offsetDays = HijriCalendarOffset.get(context).offset.toLong()
    val hijrahDate = HijrahDate.from(PrayerTimeTable.getHijriDisplayDate().plusDays(offsetDays))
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
                fontSize = (14 * textScale).sp,
                fontWeight = FontWeight.Medium
            )
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Text(
            text = hijriString,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = (14 * textScale).sp
            )
        )

        // Manual refresh button — reschedules alarms and forces immediate widget update
        Box(
            modifier = GlanceModifier
                .padding(start = (6 * sizeScale).dp)
                .size((28 * sizeScale).dp)
                .cornerRadius((14 * sizeScale).dp)
                .clickable(actionRunCallback<RefreshPrayerGridAction>()),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_refresh_24),
                contentDescription = "Refresh widget",
                modifier = GlanceModifier.size((16 * sizeScale).dp),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)
            )
        }
    }
}

@Composable
private fun PrayerGrid(
    prayerTable: PrayerTimeTable,
    nextPrayer: PrayerTime,
    textScale: Float,
    paddingScale: Float,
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
            .padding(horizontal = 4.dp, vertical = (6 * paddingScale).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        prayers.forEach { prayer ->
            PrayerItem(
                prayer = prayer,
                // Match exact prayer instance
                isNext = prayer.type == nextPrayer.type && prayer.time == nextPrayer.time,
                textScale = textScale,
                paddingScale = paddingScale,
                modifier = GlanceModifier.defaultWeight().padding(vertical = (4 * paddingScale).dp)
            )
        }
    }
}

@Composable
private fun PrayerItem(
    prayer: PrayerTime,
    isNext: Boolean,
    textScale: Float,
    paddingScale: Float,
    modifier: GlanceModifier
) {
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
                fontSize = (13 * textScale).sp,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
            )
        )

        Spacer(modifier = GlanceModifier.height((4 * paddingScale).dp))

        // Create base box modifier with corner radius
        var boxModifier = GlanceModifier.cornerRadius((8 * paddingScale).dp)

        // Explicitly handle both states
        if (isNext) {
            boxModifier = boxModifier.background(GlanceTheme.colors.primary)
        } else {
            boxModifier = boxModifier.background(androidx.compose.ui.graphics.Color.Transparent)
        }

        Box(
            modifier = boxModifier
                .padding(horizontal = (8 * paddingScale).dp, vertical = (4 * paddingScale).dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = prayer.time.format(timeFormatter),
                style = TextStyle(
                    color = if (isNext) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurfaceVariant,
                    fontSize = (15 * textScale).sp,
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
    prayerInCountdown: PrayerTime?,
    remainingMillis: Long,
    context: Context,
    textScale: Float,
    sizeScale: Float,
    paddingScale: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val isCountdownActive = prayerInCountdown != null

    // Green during countdown, default otherwise — no intermediate colors
    val bgColor = if (isCountdownActive)
        ColorProvider(androidx.compose.ui.graphics.Color(0xFF4CAF50))
    else
        GlanceTheme.colors.surfaceVariant

    val contentColor = if (isCountdownActive)
        ColorProvider(androidx.compose.ui.graphics.Color.White)
    else
        GlanceTheme.colors.onSurfaceVariant

    val methodLabel = prayerTable.method.getLabel(context).removeSuffix(" Method")

    // Reduce vertical padding during countdown to compensate for the taller
    // AndroidRemoteViews Chronometer, keeping the overall BottomRow height
    // consistent so the middle PrayerGrid doesn't get compressed.
    val verticalPad = if (isCountdownActive) (6 * paddingScale).dp else (12 * paddingScale).dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .cornerRadius(16.dp)
            // Use sizeScale (not textScale) for dp-based padding: dp layout must not
            // shrink when fontScale is large — only sp text is compensated.
            .padding(vertical = verticalPad, horizontal = (16 * sizeScale).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: method | city
        Text(
            text = "$methodLabel | ${prayerTable.city.getLabel(context)}",
            style = TextStyle(
                color = contentColor,
                fontSize = (12 * textScale).sp,
                fontWeight = FontWeight.Medium
            )
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Right: single AndroidRemoteViews embedding both the prayer name label and the
        // live-ticking Chronometer — rendered in one unified RemoteViews tree so both
        // TextViews share the same font pipeline and stay vertically aligned.
        if (prayerInCountdown != null) {
            // Clamp remaining to a strictly positive value so the Chronometer base is
            // always in the future. COUNTDOWN_MIN_REMAINING_MILLIS already ensures
            // remaining > 2 s, but the coerceAtLeast is a defensive belt-and-suspenders
            // guard against any edge case where the two diverge.
            val safeRemaining = remainingMillis.coerceAtLeast(COUNTDOWN_MIN_REMAINING_MILLIS)
            val chronometerBase = SystemClock.elapsedRealtime() + safeRemaining
            // Prayer name is embedded in the Chronometer format string so the label and
            // ticking countdown are a single text element — no layout container needed,
            // no alignment issues, safe on all launchers including MIUI.
            val prayerLabel = prayerInCountdown.type.getLabel(context)
            val remoteViews = RemoteViews(context.packageName, R.layout.widget_countdown_timer).apply {
                setChronometer(R.id.countdown_chronometer, chronometerBase, "$prayerLabel  %s", true)
                setFloat(R.id.countdown_chronometer, "setTextSize", 13f * textScale)
            }
            AndroidRemoteViews(
                remoteViews = remoteViews,
                modifier = GlanceModifier
                    // Width is a dp layout value: use sizeScale so the countdown
                    // container stays correctly sized at large system font scales.
                    .width((150 * sizeScale).dp)
                    .height((28 * paddingScale).dp)
            )
        } else {
            Text(
                text = "Next: ${nextPrayer.type.getLabel(context)}",
                style = TextStyle(
                    color = contentColor,
                    fontSize = (13 * textScale).sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

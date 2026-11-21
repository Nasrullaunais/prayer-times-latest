package me.thanish.prayers.widget.prayergrid

import android.os.SystemClock
import android.text.format.DateFormat
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import me.thanish.prayers.MainActivity
import me.thanish.prayers.R
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

private val ActiveBackground = ColorProvider(Color(0xFF4CAF50))
private val ActiveContent = ColorProvider(Color.White)
private val NoBackground = ColorProvider(Color.Transparent)

/** Sizes are designed for a 310×160 dp widget and scaled from there. */
private class Dimens(widthDp: Float, heightDp: Float, fontScale: Float) {
    private val scale = minOf(widthDp / 310f, heightDp / 160f).coerceIn(0.75f, 1.4f)

    // Text grows with the widget, not with the system font size, because the widget cannot grow to fit it.
    private val textScale = (scale / fontScale.coerceAtLeast(1f)).coerceIn(0.45f, 1.4f)

    fun dp(value: Int): Dp = (value * scale).dp
    fun sp(value: Int): TextUnit = (value * textScale).sp
    fun spFloat(value: Int): Float = value * textScale
}

@Composable
internal fun PrayerGridWidgetContent(state: PrayerGridState?) {
    val context = LocalContext.current
    val size = LocalSize.current
    val dimens = Dimens(size.width.value, size.height.value, context.resources.configuration.fontScale)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>())
            .padding(dimens.dp(12)),
        contentAlignment = Alignment.Center,
    ) {
        if (state == null) {
            Unavailable(dimens)
        } else {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Header(state, dimens)
                Spacer(GlanceModifier.height(dimens.dp(8)))
                PrayerRow(state, dimens, GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.height(dimens.dp(8)))
                Footer(state, dimens)
            }
        }
    }
}

@Composable
private fun Header(state: PrayerGridState, dimens: Dimens) {
    val style = TextStyle(fontSize = dimens.sp(14))
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(horizontal = dimens.dp(4)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = state.date.formatLocalized("EEEMMMd"),
            style = style.copy(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        Text(
            text = state.hijriDate.formatLocalized("MMMMd"),
            style = style.copy(color = GlanceTheme.colors.onSurfaceVariant),
            maxLines = 1,
        )
    }
}

@Composable
private fun PrayerRow(state: PrayerGridState, dimens: Dimens, modifier: GlanceModifier) {
    val context = LocalContext.current
    val timeFormat = DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .cornerRadius(android.R.dimen.system_app_widget_inner_radius)
            .background(GlanceTheme.colors.surfaceVariant)
            .padding(horizontal = dimens.dp(4), vertical = dimens.dp(6)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.prayers.forEach { prayer ->
            PrayerCell(
                label = prayer.type.getLabel(context),
                time = prayer.time.format(timeFormat),
                isNext = prayer == state.next,
                dimens = dimens,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun PrayerCell(label: String, time: String, isNext: Boolean, dimens: Dimens, modifier: GlanceModifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = dimens.sp(13),
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
            ),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(dimens.dp(4)))
        // Always set a background, transparent when off: Xiaomi's launcher reuses old views, so a
        // skipped background leaves a stale pill. See PRAYER_GRID_WIDGET.md, rule 3.
        val pillColor = if (isNext) GlanceTheme.colors.primary else NoBackground
        Text(
            text = time,
            modifier = GlanceModifier
                .cornerRadius(dimens.dp(8))
                .background(pillColor)
                .padding(horizontal = dimens.dp(8), vertical = dimens.dp(4)),
            style = TextStyle(
                color = if (isNext) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurfaceVariant,
                fontSize = dimens.sp(15),
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun Footer(state: PrayerGridState, dimens: Dimens) {
    val context = LocalContext.current
    val active = state.active
    val contentColor = if (active != null) ActiveContent else GlanceTheme.colors.onSurfaceVariant
    val methodLabel = state.method.getLabel(context).removeSuffix(" Method")

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(android.R.dimen.system_app_widget_inner_radius)
            .background(if (active != null) ActiveBackground else GlanceTheme.colors.surfaceVariant)
            .padding(horizontal = dimens.dp(16), vertical = dimens.dp(10)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$methodLabel | ${state.city.getLabel(context)}",
            style = TextStyle(color = contentColor, fontSize = dimens.sp(12), fontWeight = FontWeight.Medium),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        if (active != null) {
            IqamahCountdown(active, dimens)
        } else {
            Text(
                text = context.getString(R.string.prayer_grid_next, state.next.type.getLabel(context)),
                style = TextStyle(
                    color = contentColor,
                    fontSize = dimens.sp(13),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                ),
                maxLines = 1,
            )
        }
    }
}

/**
 * The launcher ticks this Chronometer, but it can't stop at zero: the alarm at [PrayerGridState.ActivePrayer.endsAt]
 * must redraw the widget, or it counts into negative numbers.
 */
@Composable
private fun IqamahCountdown(active: PrayerGridState.ActivePrayer, dimens: Dimens) {
    val context = LocalContext.current
    val remainingMillis = Duration.between(LocalDateTime.now(), active.endsAt).toMillis().coerceAtLeast(0)
    val views = RemoteViews(context.packageName, R.layout.widget_countdown_timer).apply {
        setChronometer(
            R.id.countdown_chronometer,
            SystemClock.elapsedRealtime() + remainingMillis,
            "${active.prayer.type.getLabel(context)}  %s",
            true,
        )
        setTextViewTextSize(R.id.countdown_chronometer, TypedValue.COMPLEX_UNIT_SP, dimens.spFloat(13))
    }
    // Glance cannot measure embedded views, so the countdown needs a fixed width.
    AndroidRemoteViews(views, GlanceModifier.width(dimens.dp(140)))
}

@Composable
private fun Unavailable(dimens: Dimens) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = context.getString(R.string.prayer_grid_unavailable),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = dimens.sp(14),
                fontWeight = FontWeight.Medium,
            ),
        )
        Spacer(GlanceModifier.height(dimens.dp(4)))
        Text(
            text = context.getString(R.string.prayer_grid_tap_to_open),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = dimens.sp(12)),
        )
    }
}

private fun TemporalAccessor.formatLocalized(skeleton: String): String {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(this)
}

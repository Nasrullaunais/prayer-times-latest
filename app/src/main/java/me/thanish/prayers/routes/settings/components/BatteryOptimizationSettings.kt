package me.thanish.prayers.routes.settings.components

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import me.thanish.prayers.R

/**
 * Shows battery optimization status and offers a shortcut to exempt the app.
 *
 * On Android 12+ battery-optimised apps may have alarms deferred by Doze and
 * App Standby. The app uses AlarmManager.setAlarmClock for prayer-time alarms
 * (the most privileged API and exempt from Doze), so the exemption is not
 * strictly required — but granting it removes a secondary class of delays on
 * any device that respects Doze, which is the platform default on Android 12+.
 *
 * The exemption prompt is useful on every device that has battery optimization
 * (Pixel, Samsung, OnePlus, etc.), not any specific OEM, so the copy is
 * manufacturer-agnostic.
 */
@Composable
fun BatteryOptimizationSettings(enabled: Boolean) {
    val context = LocalContext.current
    val powerManager = context.getSystemService(PowerManager::class.java)

    var isExempt by remember {
        mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
    }
    OnResume { isExempt = powerManager.isIgnoringBatteryOptimizations(context.packageName) }

    AnimatedVisibility(
        visible = enabled,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        SettingStatusCard(
            title = context.getString(R.string.route_settings_battery_title),
            message = if (isExempt)
                context.getString(R.string.route_settings_battery_exempt)
            else
                context.getString(R.string.route_settings_battery_not_exempt),
            isOk = isExempt,
            buttonText = context.getString(R.string.route_settings_battery_disable),
            onButtonClick = {
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Log.w("BatteryOpt", "Failed to open battery settings", e)
                }
            },
        )
    }
}

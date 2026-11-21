package me.thanish.prayers.routes.settings

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.AlarmManagerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.thanish.prayers.R
import me.thanish.prayers.device.RequestPermission
import me.thanish.prayers.domain.GlobalPrayerOffset
import me.thanish.prayers.domain.HijriCalendarOffset
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.domain.NotificationSound
import me.thanish.prayers.domain.PrayerNotificationOffsets
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeType
import me.thanish.prayers.routes.RouteSpec
import me.thanish.prayers.routes.RouteType
import me.thanish.prayers.routes.settings.components.AdvancedNotificationSettings
import me.thanish.prayers.routes.settings.components.AutostartSettings
import me.thanish.prayers.routes.settings.components.BatteryOptimizationSettings
import me.thanish.prayers.routes.settings.components.FeedbackIconButtons
import me.thanish.prayers.routes.settings.components.GlobalPrayerOffsetSlider
import me.thanish.prayers.routes.settings.components.HijriDateModeSettings
import me.thanish.prayers.routes.settings.components.HijriCalendarOffsetSlider
import me.thanish.prayers.routes.settings.components.SelectCityDropdown
import me.thanish.prayers.routes.settings.components.SelectMethodDropdown
import me.thanish.prayers.routes.settings.components.SelectNotificationSoundButton
import me.thanish.prayers.routes.settings.components.SelectOffsetToggle
import me.thanish.prayers.routes.settings.components.SettingsSectionWithTitle
import me.thanish.prayers.routes.settings.components.TestNotificationButton
import me.thanish.prayers.theme.PrayersTheme
import me.thanish.prayers.worker.NotificationWorker
import me.thanish.prayers.worker.SchedulerWorker
import me.thanish.prayers.worker.scheduleAlarmsNow

/**
 * Describes the route to use with navigation.
 */
val SettingsRouteSpec = RouteSpec(
    name = "settings",
    text = R.string.route_settings_name,
    type = RouteType.PRIMARY,
    icon = { Pair(Icons.Filled.Settings, Icons.Outlined.Settings) },
    content = { nav: NavController, modifier: Modifier -> SettingsRoute(nav, modifier) }
)

@Composable
fun SettingsRoute(nav: NavController, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var city by remember { mutableStateOf(PrayerTimeCity.get(context)) }
    var method by remember { mutableStateOf(PrayerTimeMethod.get(context)) }
    var offset by remember { mutableStateOf(NotificationOffset.get(context)) }
    var globalOffset by remember { mutableStateOf(GlobalPrayerOffset.get(context)) }
    var hijriOffset by remember { mutableStateOf(HijriCalendarOffset.get(context)) }
    var prayerOffsets by remember { mutableStateOf(PrayerNotificationOffsets.get(context)) }
    var notificationSound by remember { mutableStateOf(NotificationSound.get(context)) }

    val onCityChange = { selectedCity: PrayerTimeCity ->
        city = selectedCity
        PrayerTimeCity.set(context, selectedCity)

        // Force widget reschedule for new city so all widget types reflect new times
        coroutineScope.launch(Dispatchers.IO) {
            try {
                me.thanish.prayers.widget.WidgetAlarmScheduler.rescheduleAll(context)
            } catch (_: Exception) {
                // best-effort; ignore failures
            }
        }

        if (NotificationOffset.isEnabled(context)) {
            coroutineScope.launch(Dispatchers.IO) {
                SchedulerWorker.schedule(nav.context, method, selectedCity)
            }
        }
    }

    val onMethodChange = { selectedMethod: PrayerTimeMethod ->
        method = selectedMethod
        PrayerTimeMethod.set(context, selectedMethod)

        val effectiveCity = if (selectedMethod == PrayerTimeMethod.old_method) {
            PrayerTimeCity.colombo
        } else {
            city
        }
        if (effectiveCity != city) {
            city = effectiveCity
            PrayerTimeCity.set(context, effectiveCity)
        }

        // Force widget reschedule for new method so alarms reflect new times
        coroutineScope.launch(Dispatchers.IO) {
            try {
                me.thanish.prayers.widget.WidgetAlarmScheduler.rescheduleAll(context)
            } catch (_: Exception) {
                // best-effort; ignore failures
            }
        }

        if (NotificationOffset.isEnabled(context)) {
            coroutineScope.launch(Dispatchers.IO) {
                SchedulerWorker.schedule(nav.context, selectedMethod, effectiveCity)
            }
        }
    }

    val onOffsetChange = { selectedOffset: NotificationOffset ->
        offset = selectedOffset
        NotificationOffset.set(context, selectedOffset)
        if (NotificationOffset.isEnabled(context)) {
            coroutineScope.launch(Dispatchers.IO) {
                SchedulerWorker.schedule(nav.context, method, city)
            }
        } else {
            // Notifications just got disabled — cancel any armed prayer alarms and take
            // down anything already showing. SchedulerWorker.schedule skips this work when
            // notifications are off, so we have to do it explicitly here.
            coroutineScope.launch(Dispatchers.IO) {
                me.thanish.prayers.worker.NotificationWorker.cancelAll(nav.context)
                me.thanish.prayers.worker.NotificationWorker.clearActiveNotifications(nav.context)
            }
        }
        Unit
    }

    val onGlobalOffsetChange = { selectedOffset: GlobalPrayerOffset ->
        globalOffset = selectedOffset
        GlobalPrayerOffset.set(context, selectedOffset)
        if (NotificationOffset.isEnabled(context)) {
            coroutineScope.launch(Dispatchers.IO) {
                SchedulerWorker.schedule(nav.context, method, city)
            }
        }
    }

    val onHijriOffsetChange = { selectedOffset: HijriCalendarOffset ->
        hijriOffset = selectedOffset
        HijriCalendarOffset.set(context, selectedOffset)
        coroutineScope.launch(Dispatchers.IO) {
            try {
                me.thanish.prayers.widget.WidgetAlarmScheduler.rescheduleAll(context)
            } catch (_: Exception) {}
        }
        Unit
    }

    val onPrayerOffsetChange = { prayerType: PrayerTimeType, newOffset: Int ->
        prayerOffsets = prayerOffsets.withOffset(prayerType, newOffset)
        PrayerNotificationOffsets.setForPrayer(context, prayerType, newOffset)
        if (NotificationOffset.isEnabled(context)) {
            coroutineScope.launch(Dispatchers.IO) {
                SchedulerWorker.schedule(nav.context, method, city)
            }
        }
    }

    val onNotificationSoundChange = { selectedSound: NotificationSound ->
        notificationSound = selectedSound
        NotificationSound.set(context, selectedSound)
        // Recreate the notification channel with the new sound — done on IO to avoid
        // any risk of blocking the main thread with DataStore reads inside initialize().
        coroutineScope.launch(Dispatchers.IO) {
            NotificationWorker.initialize(context, selectedSound)
        }
        Unit
    }

    val onTestNotification = { delay: Long ->
        NotificationWorker.scheduleTestNotification(context, delay)
    }

    val alarmManager = remember { context.getSystemService(AlarmManager::class.java) }
    var canScheduleExactAlarms by remember {
        mutableStateOf(
            alarmManager != null && AlarmManagerCompat.canScheduleExactAlarms(alarmManager)
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val exactAlarmsAvailable = alarmManager != null &&
            AlarmManagerCompat.canScheduleExactAlarms(alarmManager)
        val becameAvailable = !canScheduleExactAlarms && exactAlarmsAvailable
        canScheduleExactAlarms = exactAlarmsAvailable
        if (becameAvailable && NotificationOffset.isEnabled(context)) {
            coroutineScope.launch(Dispatchers.IO) {
                SchedulerWorker.initialize(context)
                me.thanish.prayers.widget.WidgetAlarmScheduler.rescheduleAll(context)
            }
        }
    }

    if (NotificationOffset.isEnabled(context) &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
        RequestPermission(
            requestedPermissions = arrayOf(POST_NOTIFICATIONS),
            // The permission is what was blocking us — create the channel and arm the
            // alarms now. Without this, granting from Settings changed nothing until the
            // next cold start.
            handleSuccess = { scheduleAlarmsNow(context) },
            handleFailure = { }
        )
    }

    SettingsRouteView(
        city,
        onCityChange,
        method,
        onMethodChange,
        offset,
        onOffsetChange,
        globalOffset,
        onGlobalOffsetChange,
        hijriOffset,
        onHijriOffsetChange,
        prayerOffsets,
        onPrayerOffsetChange,
        notificationSound,
        onNotificationSoundChange,
        onTestNotification,
        canScheduleExactAlarms,
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                )
            }
        },
        modifier
    )
}

@Composable
fun SettingsRouteView(
    city: PrayerTimeCity,
    onCityChange: (PrayerTimeCity) -> Unit,
    method: PrayerTimeMethod,
    onMethodChange: (PrayerTimeMethod) -> Unit,
    offset: NotificationOffset,
    onOffsetChange: (NotificationOffset) -> Unit,
    globalOffset: GlobalPrayerOffset,
    onGlobalOffsetChange: (GlobalPrayerOffset) -> Unit,
    hijriOffset: HijriCalendarOffset,
    onHijriOffsetChange: (HijriCalendarOffset) -> Unit,
    prayerOffsets: PrayerNotificationOffsets,
    onPrayerOffsetChange: (PrayerTimeType, Int) -> Unit,
    notificationSound: NotificationSound,
    onNotificationSoundChange: (NotificationSound) -> Unit,
    onTestNotification: (Long) -> Unit,
    canScheduleExactAlarms: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvancedHijriSettings by remember(hijriOffset.offset) {
        mutableStateOf(
            hijriOffset.offset != HijriCalendarOffset.DISABLED_OFFSET &&
                hijriOffset.offset != HijriCalendarOffset.DEFAULT_OFFSET
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        SettingsSectionWithTitle(
            titleText = stringResource(R.string.route_settings_section_methodology),
            descriptionText = stringResource(R.string.route_settings_section_methodology_details),
        ) {
            SelectMethodDropdown(method, onMethodChange)
            SelectCityDropdown(city, method, onCityChange)
        }

        SettingsSectionWithTitle(
            titleText = stringResource(R.string.route_settings_section_notifications),
            descriptionText = stringResource(R.string.route_settings_section_notifications_details),
        ) {
            SelectOffsetToggle(offset, onOffsetChange)
            AutostartSettings()

            AnimatedVisibility(
                visible = offset.isEnabled(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SelectNotificationSoundButton(notificationSound, onNotificationSoundChange)
                    if (!canScheduleExactAlarms) {
                        Button(
                            onClick = onOpenExactAlarmSettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enable exact alarm access")
                        }
                    }
                    GlobalPrayerOffsetSlider(globalOffset, onGlobalOffsetChange)
                    AdvancedNotificationSettings(
                        enabled = offset.isEnabled(),
                        offsets = prayerOffsets,
                        onOffsetChange = onPrayerOffsetChange,
                        globalOffset = globalOffset.offset
                    )
                    BatteryOptimizationSettings(enabled = true)
                }
            }
        }

        SettingsSectionWithTitle(
            titleText = stringResource(R.string.route_settings_section_corrections),
            descriptionText = stringResource(R.string.route_settings_section_corrections_details),
        ) {
            HijriDateModeSettings(hijriOffset, onHijriOffsetChange)

            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvancedHijriSettings = !showAdvancedHijriSettings }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.route_settings_hijri_advanced_show),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.route_settings_hijri_calendar_offset_days),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = "Use this only if local moon sighting is different.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 4.dp),
                                lineHeight = 14.sp
                            )
                        }
                        Icon(
                            imageVector = if (showAdvancedHijriSettings) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (showAdvancedHijriSettings) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    AnimatedVisibility(
                        visible = showAdvancedHijriSettings,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                            HijriCalendarOffsetSlider(hijriOffset, onHijriOffsetChange)
                        }
                    }
                }
            }
        }

        SettingsSectionWithTitle(
            titleText = stringResource(R.string.route_settings_section_development),
            descriptionText = stringResource(R.string.route_settings_section_development_details),
        ) {
            FeedbackIconButtons()
            // Always available: this is the only way a user (or we) can confirm that
            // notifications actually fire on their device.
            Spacer(Modifier.height(32.dp))
            TestNotificationButton(onTestNotification)
        }
    }
}

@Preview
@Composable
fun SettingsRoutePreview() {
    val city = PrayerTimeCity.colombo
    val method = PrayerTimeMethod.acju
    val offset = NotificationOffset(10)
    val globalOffset = GlobalPrayerOffset(0)
    val hijriOffset = HijriCalendarOffset(0)
    val prayerOffsets = PrayerNotificationOffsets()
    val notificationSound = NotificationSound(null)
    val onCityChange: (PrayerTimeCity) -> Unit = {}
    val onMethodChange: (PrayerTimeMethod) -> Unit = {}
    val onOffsetChange: (NotificationOffset) -> Unit = {}
    val onGlobalOffsetChange: (GlobalPrayerOffset) -> Unit = {}
    val onHijriOffsetChange: (HijriCalendarOffset) -> Unit = {}
    val onPrayerOffsetChange: (PrayerTimeType, Int) -> Unit = { _, _ -> }
    val onNotificationSoundChange: (NotificationSound) -> Unit = {}
    val onTestNotification: (Long) -> Unit = {}

    PrayersTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            SettingsRouteView(
                city,
                onCityChange,
                method,
                onMethodChange,
                offset,
                onOffsetChange,
                globalOffset,
                onGlobalOffsetChange,
                hijriOffset,
                onHijriOffsetChange,
                prayerOffsets,
                onPrayerOffsetChange,
                notificationSound,
                onNotificationSoundChange,
                onTestNotification,
                true,
                {},
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

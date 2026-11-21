> **Outdated.** This describes an older Prayer Grid design. See [PRAYER_GRID_WIDGET.md](PRAYER_GRID_WIDGET.md).

# Prayer Grid Widget Countdown Timer Fix

## Problem
The Iqamah countdown timer in the Prayer Grid widget was not updating in real-time. Updates were occurring every 1.5 minutes or more, causing a stuttering, unreliable countdown experience.

## Root Cause
1. The original implementation used a 5-second update interval with `setExactAndAllowWhileIdle`, which was still too infrequent for a smooth countdown
2. Android's Doze mode and battery optimizations were delaying even these 5-second alarms
3. No proper fallback handling for devices where exact alarm scheduling might fail

## Solution Implemented

### 1. Real-Time 1-Second Updates
Changed the countdown update interval from 5 seconds to 1 second for truly real-time countdown updates:

```kotlin
private const val COUNTDOWN_UPDATE_INTERVAL = 1000L // 1 second for real-time updates
```

### 2. Enhanced Alarm Scheduling with API Level Handling
Improved the alarm scheduling logic to properly handle different Android versions:

```kotlin
// Use setExactAndAllowWhileIdle for Android 6.0+ to bypass Doze mode
if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
} else {
    alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
}
```

### 3. Permission Checking for Android 12+
Added explicit permission checks for exact alarm scheduling on Android 12 and above:

```kotlin
if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
    if (!alarmManager.canScheduleExactAlarms()) {
        Log.e(TAG, "Cannot schedule exact alarms - permission not granted")
        // Falls back to non-exact alarms
    }
}
```

### 4. Robust Error Handling and Fallback
Implemented comprehensive error handling with fallback to inexact alarms if exact alarms fail:

```kotlin
try {
    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
} catch (se: SecurityException) {
    Log.w(TAG, "Failed to schedule exact alarm, falling back to inexact", se)
    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
}
```

### 5. Enhanced Logging
Added detailed logging throughout the countdown lifecycle to help diagnose issues:
- Log when countdown starts
- Log each countdown update with prayer name
- Log when countdown ends
- Log alarm scheduling times and success/failure

### 6. Fixed Intent Actions
Corrected the intent action handling to use `Intent.ACTION_TIME_SET` instead of the non-standard `ACTION_TIME_CHANGED`.

## Technical Details

### How It Works
1. When a prayer time arrives, `schedulePrayerTimeAlarms()` detects if we're in a countdown period
2. If in countdown, it starts the repeating 1-second alarm via `scheduleRepeatingCountdownAlarm()`
3. Each alarm fires, updates the widget, and immediately reschedules itself for 1 second later
4. This self-chaining continues until the countdown period ends (10 minutes)
5. When countdown ends, the alarm is cancelled and not rescheduled

### Key Components Modified

#### PrayerGridWidgetAlarmReceiver.kt
- `scheduleRepeatingCountdownAlarm()`: Changed interval to 1 second with robust error handling
- `onReceive()`: Enhanced countdown detection and logging
- `scheduleExactAlarm()`: Added API level checks and fallback handling

#### CountdownUpdateWorker.kt
- Added deprecation notice explaining that AlarmManager approach is now used instead
- Kept for backward compatibility but no longer actively scheduled

### Permissions Required
Already present in AndroidManifest.xml:
- `USE_EXACT_ALARM`: For core alarm functionality
- `SCHEDULE_EXACT_ALARM`: For precise alarm scheduling on Android 12+
- `RECEIVE_BOOT_COMPLETED`: To reschedule alarms after device restart

## Testing Recommendations

1. **Normal Operation**: Verify countdown updates every second during Iqamah period
2. **Doze Mode**: Test with device in Doze mode to ensure updates still occur
3. **Battery Saver**: Test with battery saver enabled
4. **Different Android Versions**: Test on Android 6, 10, 12, and 14+
5. **Device Reboot**: Ensure alarms reschedule properly after reboot
6. **Time Change**: Verify proper handling when user changes system time

## Performance Considerations

### Battery Impact
- 1-second updates only occur during 10-minute countdown periods (5 prayers per day)
- Total active time: ~50 minutes per day
- Uses `RTC_WAKEUP` to ensure reliability, but only during countdown
- Outside countdown periods, widget updates at prayer time transitions only

### Memory Impact
- Minimal - single BroadcastReceiver with lightweight alarm scheduling
- No background services running continuously
- Glance widget framework handles efficient UI updates

## Monitoring
Check logcat for "PrayerGridAlarm" tag to monitor:
- Countdown start/stop events
- Update frequency
- Any alarm scheduling failures
- Permission issues

Example logcat filter:
```
adb logcat -s PrayerGridAlarm:D
```

## Future Improvements
1. Consider adding user preference for countdown update frequency (1s, 2s, 5s)
2. Add battery-aware countdown that adjusts frequency based on battery level
3. Implement foreground service for guaranteed countdown updates during Doze (if needed)


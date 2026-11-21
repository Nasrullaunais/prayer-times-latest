> **Outdated.** This describes an older Prayer Grid design. See [PRAYER_GRID_WIDGET.md](PRAYER_GRID_WIDGET.md).

# Prayer Widget State Changes Documentation

## Overview
This document explains the prayer widget state management system for the PrayerGrid widget. The widget displays prayer times and shows visual feedback with countdown timers during prayer periods.

## State Definitions

The widget has three distinct states:

### 1. NORMAL State
- **When**: Outside of any prayer window
- **Visual**: 
  - Background: `surfaceVariant` (default gray)
  - Text: `onSurfaceVariant`
  - Display: "Next: [Prayer Name]"
- **Duration**: All times except during prayer windows

### 2. GREEN_COUNTDOWN State
- **When**: From prayer time (T) until iqamah time (T + 10 minutes)
- **Visual**:
  - Background: `primaryContainer` (green/teal)
  - Text: `onPrimaryContainer`
  - Display: "[Prayer Name] M:SS" (positive countdown from 10:00 to 0:00)
- **Duration**: 10 minutes (600 seconds)
- **Purpose**: Indicates prayer time has arrived, counting down to iqamah

### 3. RED_COUNTDOWN State
- **When**: From iqamah time (T + 10 min) until end (T + 12 minutes)
- **Visual**:
  - Background: Light red (#FFCDD2)
  - Text: Dark red (#B71C1C)
  - Display: "[Prayer Name] -M:SS" (negative countdown from -0:00 to -2:00)
- **Duration**: 2 minutes (120 seconds)
- **Purpose**: Indicates iqamah has passed, urgency to complete prayer

## Timeline Example

For Dhohr prayer at 12:30 PM:

```
12:29:59 → NORMAL state: "Next: Dhohr"
12:30:00 → GREEN_COUNTDOWN: "Dhohr 10:00"
12:35:00 → GREEN_COUNTDOWN: "Dhohr 5:00"
12:39:59 → GREEN_COUNTDOWN: "Dhohr 0:01"
12:40:00 → RED_COUNTDOWN: "Dhohr -0:00"
12:41:00 → RED_COUNTDOWN: "Dhohr -1:00"
12:41:59 → RED_COUNTDOWN: "Dhohr -1:59"
12:42:00 → NORMAL state: "Next: Asr"
```

## Alarm Scheduling

The widget uses exact alarms to trigger updates at critical moments:

### Per Prayer (excluding Shuruk)
1. **T (Prayer Time)**: Enter GREEN_COUNTDOWN state
2. **T + 10 min (Iqamah)**: Enter RED_COUNTDOWN state
3. **T + 12 min (End)**: Return to NORMAL state

### Example for 5 Daily Prayers
- Fajr: 3 alarms
- Dhohr: 3 alarms
- Asr: 3 alarms
- Maghrib: 3 alarms
- Isha: 3 alarms
- **Total**: 15 exact alarms per day

### Safety Net
- **WorkManager**: Periodic refresh every 30 minutes as fallback
- Ensures widget updates even if exact alarms fail

## Implementation Details

### State Calculation Logic
Located in `PrayerGridWidgetContent.kt` → `BottomRow()`:

```kotlin
for (prayer in prayerTable.toList()) {
    if (prayer.type == PrayerTimeType.shuruk) continue
    
    val prayerTime = prayer.getEpochMilli()
    val iqamahTime = prayerTime + 10 * 60 * 1000L
    val endTime = iqamahTime + 2 * 60 * 1000L
    
    when {
        now >= prayerTime && now < iqamahTime -> GREEN_COUNTDOWN
        now >= iqamahTime && now < endTime -> RED_COUNTDOWN
    }
}
```

### Countdown Display
- **Format**: `M:SS` (e.g., "9:45", "0:03")
- **Negative Format**: `-M:SS` (e.g., "-0:30", "-1:59")
- **Calculation**:
  ```kotlin
  val minutes = abs(remainingMillis / 60000)
  val seconds = abs((remainingMillis % 60000) / 1000)
  val sign = if (remainingMillis < 0) "-" else ""
  ```

### Alarm Scheduling
Located in `PrayerGridWidgetAlarmReceiver.kt` → `schedulePrayerTimeAlarms()`:

- Uses deterministic request codes: `REQUEST_CODE_BASE + prayerIndex*10 + eventIndex`
- Request code range: 7000-7199 (allows up to 20 prayers with 10 events each)
- Uses `setExactAndAllowWhileIdle()` for Android M+ to ensure delivery during Doze mode

## Key Benefits

1. **Precise Timing**: Widget updates exactly when state changes occur
2. **Battery Efficient**: No per-minute polling, only updates at necessary moments
3. **Clear Visual Feedback**: Users can see countdown and state changes instantly
4. **Urgency Indication**: Red state clearly indicates time sensitivity

## Maintenance Notes

### When to Reschedule Alarms
Call `PrayerGridWidgetAlarmReceiver.forceReschedule(context)` when:
- City changes
- Calculation method changes
- Date changes (automatic via daily alarms)

### Debugging
Enable logs with tag `PrayerGridAlarm` to see:
- Alarm scheduling events
- Widget update triggers
- State calculation results

### Testing Different States
To test states without waiting:
1. GREEN_COUNTDOWN: Set system time to prayer time
2. RED_COUNTDOWN: Set system time to prayer time + 10 minutes
3. NORMAL: Set system time to prayer time + 12 minutes

## File Locations

- **State Logic**: `android/app/src/main/java/me/thanish/prayers/widget/prayergrid/PrayerGridWidgetContent.kt`
- **Alarm Management**: `android/app/src/main/java/me/thanish/prayers/widget/prayergrid/PrayerGridWidgetAlarmReceiver.kt`
- **Widget Definition**: `android/app/src/main/java/me/thanish/prayers/widget/prayergrid/PrayerGridWidget.kt`

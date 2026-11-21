> **Outdated.** This describes an older Prayer Grid design. See [PRAYER_GRID_WIDGET.md](PRAYER_GRID_WIDGET.md).

# PrayerGrid Widget Complete Rework

## Summary
Complete rework of the PrayerGrid widget countdown system to be more reliable and accurate with instant updates during prayer times.

## Key Changes

### 1. New Countdown Behavior
- **Countdown Duration**: 10 minutes starting from adhan (prayer) time
- **Three Color States**:
  - 🟢 **Green** (10:00 → 5:00): First 5 minutes
  - 🟠 **Orange** (5:00 → 2:00): Middle 3 minutes  
  - 🔴 **Red** (2:00 → 0:00): Last 2 minutes
- **Countdown Display**: Shows minutes and seconds (e.g., "Fajr 4:23")
- **Auto-Reset**: Immediately returns to normal state when countdown reaches 0:00

### 2. Smart Scheduling System
The widget uses a sophisticated alarm scheduling approach:

#### During Normal State (No Active Countdown)
- **30-minute periodic updates** via WorkManager as a safety net
- **Exact alarms** scheduled at key prayer transition points

#### During Countdown (10-minute active period)
- **1-second interval updates** for real-time countdown display
- Uses `setExactAndAllowWhileIdle` with self-chaining for precision
- Automatically stops when countdown ends

### 3. Alarm Schedule per Prayer
For each prayer (Fajr, Dhohr, Asr, Maghrib, Isha), the system schedules:
1. **T+0:00** - Prayer time starts → Green state begins, start 1-second repeating alarm
2. **T+5:00** - Transition to Orange state
3. **T+8:00** - Transition to Red state  
4. **T+10:00** - Countdown ends → Back to normal, cancel repeating alarm

### 4. Widget Display Logic
- **During countdown**: Bottom pill shows the countdown with colored background
- **After countdown ends**: Shows "Next: [PrayerName]" for the upcoming prayer
- **Grid highlight**: The next prayer (after the current one) is highlighted, not the one in countdown

### 5. Battery Optimization
- **Minimal updates** when not in countdown (every 30 minutes)
- **Precise updates** only during the 10-minute countdown periods
- **Automatic cleanup** - repeating alarm cancels itself when countdown ends
- **No unnecessary rescheduling** - alarms are only rescheduled on city/method changes

## Technical Implementation

### Files Modified
1. **PrayerGridWidgetAlarmReceiver.kt**
   - Completely rewritten alarm scheduling logic
   - Added repeating countdown alarm with 1-second intervals
   - Self-managing alarm lifecycle (starts/stops automatically)

2. **PrayerGridWidgetContent.kt**
   - New countdown state detection with three color phases
   - Real-time remaining time calculation with seconds
   - Smart "next prayer" detection (excludes prayer in countdown)

### Key Functions

#### `schedulePrayerTimeAlarms()`
Schedules all prayer-related alarms for the day with deterministic request codes.

#### `scheduleRepeatingCountdownAlarm()`
Schedules a single alarm 1 second in the future. The receiver reschedules it if still in countdown.

#### `findCurrentCountdownPrayer()`
Checks if current time falls within any prayer's 10-minute countdown window.

#### `onReceive()`
Handles both one-time transition alarms and repeating countdown alarms, automatically managing the repeating alarm lifecycle.

## Testing Recommendations

1. **Manual Time Testing**: Use ADB to change system time and test each transition
   ```bash
   adb shell su 0 toybox date 020308002026  # Feb 3, 08:00, 2026
   ```

2. **Check Transitions**: Verify color changes at 5:00 and 2:00 remaining

3. **Verify Auto-Stop**: Ensure countdown stops at 0:00 and returns to normal

4. **Check Next Prayer**: After countdown, verify the correct next prayer is highlighted

5. **Battery Impact**: Monitor with `adb shell dumpsys batterystats`

## Expected Behavior

### Scenario 1: Fajr Prayer at 5:30 AM
- **5:30:00** - Green pill appears: "Fajr 10:00"
- **5:35:00** - Orange pill: "Fajr 5:00"
- **5:38:00** - Red pill: "Fajr 2:00"
- **5:40:00** - Back to normal: "Next: Dhohr"
- **Grid**: Dhohr is highlighted during countdown, then next prayer after

### Scenario 2: Between Prayers
- Widget updates every 30 minutes
- Shows "Next: [PrayerName]"
- That prayer is highlighted in the grid

## Troubleshooting

### Widget Not Updating
1. Check if alarms are scheduled: `adb shell dumpsys alarm | grep PrayerGrid`
2. Verify WorkManager: `adb shell dumpsys jobscheduler | grep prayers`
3. Check logs: `adb logcat | grep PrayerGridAlarm`

### Countdown Not Starting
- Ensure device allows exact alarms
- Check battery optimization settings for the app
- Verify prayer times are correct in settings

### Colors Not Changing
- Check if repeating alarm is active during countdown
- Verify time calculations in widget content
- Look for any exceptions in logcat

## Performance Notes
- **CPU Impact**: Negligible - only active during 10-minute windows (5 prayers × 10 min = 50 min/day)
- **Battery Impact**: Minimal - uses exact alarms efficiently
- **Memory**: No change - no additional persistent data
- **Network**: None - all calculations are local

## Future Enhancements (Optional)
1. Vibration/sound at key transitions
2. Configurable countdown duration
3. Different countdown styles per prayer
4. Customizable colors per state

